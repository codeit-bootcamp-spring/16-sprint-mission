package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import jakarta.persistence.EntityManager;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 실제 MessageRepository의 커서 조회, 페이징·정렬, 집계, 삭제 쿼리를 H2에서 검증합니다.
 */
@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@DisplayName("메시지 레포지토리 슬라이스 테스트")
class MessageRepositoryTest {

    private static final Instant T1 = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant T2 = Instant.parse("2026-01-02T00:00:00Z");
    private static final Instant T3 = Instant.parse("2026-01-03T00:00:00Z");

    // 서비스와 같은 정렬 조건
    private static final Sort SORT = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    @Autowired
    private MessageRepository messages;

    @Autowired
    private EntityManager entityManager;

    @MockitoBean
    private BinaryContentStorage storage;

    private User author;
    private Channel channel;
    private Channel emptyChannel;

    @BeforeEach
    void setUp() {
        author = new User("mina", "mina@example.org", "hash", null);
        channel = new Channel("general", "설명");
        emptyChannel = new Channel("empty", "설명");
        entityManager.persist(author);
        entityManager.persist(channel);
        entityManager.persist(emptyChannel);
    }

    @Test
    @DisplayName("채널의 메시지를 모두 조회한다")
    void findAllByChannelId_returnsMessages() {
        Message first = saveMessage(T1);
        Message second = saveMessage(T2);
        clear();

        List<Message> result = messages.findAllByChannel_Id(channel.getId());

        assertThat(result).extracting(Message::getId)
                .containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    @Test
    @DisplayName("메시지가 없는 채널은 빈 목록을 반환한다")
    void findAllByChannelId_returnsEmpty() {
        saveMessage(T1);
        clear();

        List<Message> result = messages.findAllByChannel_Id(emptyChannel.getId());

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("최신순으로 첫 페이지와 작성자 정보를 조회한다")
    void findAllByChannelId_returnsSortedSlice() {
        saveMessage(T1);
        Message middle = saveMessage(T2);
        Message latest = saveMessage(T3);
        clear();

        Slice<Message> result = messages.findAllByChannel_Id(channel.getId(), page(2));

        assertThat(result).extracting(Message::getId)
                .containsExactly(latest.getId(), middle.getId());
        assertThat(result.hasNext()).isTrue();
        User loaded = result.getContent().get(0).getAuthor();
        assertThat(Hibernate.isInitialized(loaded)).isTrue();
        assertThat(Hibernate.isInitialized(loaded.getStatus())).isTrue();
    }

    @Test
    @DisplayName("메시지가 없는 채널은 빈 Slice를 반환한다")
    void findAllByChannelIdWithPage_returnsEmptySlice() {
        saveMessage(T1);
        clear();

        Slice<Message> result = messages.findAllByChannel_Id(emptyChannel.getId(), page(2));

        assertThat(result).isEmpty();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("생성 시각이 같으면 커서 ID 다음의 메시지를 누락 없이 조회한다")
    void findAllByChannelIdWithCursor_returnsNextMessages() {
        saveMessage(T1);
        saveMessage(T2);
        saveMessage(T2);
        clear();
        // DB의 UUID 정렬 순서를 기준으로 커서를 고른다.
        List<Message> ordered = messages.findAllByChannel_Id(channel.getId(), page(3)).getContent();
        Message cursor = ordered.get(0);

        Slice<Message> result = messages.findAllByChannelIdWithCursor(
                channel.getId(), cursor.getCreatedAt(), cursor.getId(), page(10));

        assertThat(result).extracting(Message::getId)
                .containsExactly(ordered.get(1).getId(), ordered.get(2).getId());
    }

    /**
     * 경계 시각에 남은 메시지와 다음 페이지에 속한 메시지를 구분합니다.
     */
    @Test
    @DisplayName("경계 조회는 같은 시각의 나머지만 ID 내림차순으로 반환하고 이전 시각은 제외한다")
    void findRemainingAtBoundary_returnsOnlyTiesInDescendingOrder() {
        // Given — 같은 시각 세 건과 더 오래된 한 건을 저장하고 DB 정렬 순서로 커서를 정한다.
        saveMessage(T1);
        saveMessage(T2);
        saveMessage(T2);
        saveMessage(T2);
        clear();
        List<Message> ordered = messages.findAllByChannel_Id(channel.getId(), page(4)).getContent();

        // When — 첫 번째 메시지 다음의 동시각 메시지만 조회한다.
        List<Message> result = messages.findRemainingAtBoundary(channel.getId(), T2, ordered.get(0).getId());

        // Then — 이전 시각 메시지는 다음 페이지 존재 여부에만 반영된다.
        assertThat(result).extracting(Message::getId)
                .containsExactly(ordered.get(1).getId(), ordered.get(2).getId());
        assertThat(messages.existsByChannel_IdAndCreatedAtLessThan(channel.getId(), T2)).isTrue();
        assertThat(messages.existsByChannel_IdAndCreatedAtLessThan(channel.getId(), T1)).isFalse();
        assertThat(messages.findRemainingAtBoundary(channel.getId(), T2, ordered.get(2).getId())).isEmpty();
    }

    @Test
    @DisplayName("가장 오래된 메시지가 커서이면 빈 Slice를 반환한다")
    void findAllByChannelIdWithCursor_returnsEmptyAtEnd() {
        Message oldest = saveMessage(T1);
        saveMessage(T2);
        clear();

        Slice<Message> result = messages.findAllByChannelIdWithCursor(
                channel.getId(), T1, oldest.getId(), page(10));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("날짜 커서보다 이전에 생성된 메시지만 조회한다")
    void findAllByCreatedAtLessThan_returnsOlderMessages() {
        Message older = saveMessage(T1);
        saveMessage(T2);
        saveMessage(T3);
        clear();

        Slice<Message> result = messages.findAllByChannel_IdAndCreatedAtLessThan(
                channel.getId(), T2, page(10));

        assertThat(result).extracting(Message::getId).containsExactly(older.getId());
    }

    @Test
    @DisplayName("날짜 커서 이전의 메시지가 없으면 빈 Slice를 반환한다")
    void findAllByCreatedAtLessThan_returnsEmpty() {
        saveMessage(T1);
        clear();

        Slice<Message> result = messages.findAllByChannel_IdAndCreatedAtLessThan(
                channel.getId(), T1, page(10));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("지정한 채널의 메시지를 삭제한다")
    void deleteByChannelId_deletesMessages() {
        saveMessage(T1);
        clear();

        messages.deleteByChannel_Id(channel.getId());
        clear();

        assertThat(messages.count()).isZero();
    }

    @Test
    @DisplayName("다른 채널 ID로 삭제하면 메시지가 유지된다")
    void deleteByChannelId_keepsOtherMessages() {
        saveMessage(T1);
        clear();

        messages.deleteByChannel_Id(emptyChannel.getId());
        clear();

        assertThat(messages.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("여러 채널의 최근 메시지 시각을 조회한다")
    void findLastMessageAtByChannelIds_returnsLatest() {
        saveMessage(T1);
        saveMessage(T3);
        clear();

        List<Object[]> result = messages.findLastMessageAtByChannelIds(
                List.of(channel.getId(), emptyChannel.getId()));

        assertThat(result).hasSize(1);
        assertThat(result.get(0)[0]).isEqualTo(channel.getId());
        assertThat(result.get(0)[1]).isEqualTo(T3);
    }

    @Test
    @DisplayName("채널에 메시지가 없으면 집계 결과가 비어 있다")
    void findLastMessageAtByChannelIds_returnsEmpty() {
        List<Object[]> result =
                messages.findLastMessageAtByChannelIds(List.of(emptyChannel.getId()));

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("단일 채널의 최근 메시지 시각을 조회한다")
    void findLastMessageAtByChannelId_returnsLatest() {
        saveMessage(T1);
        saveMessage(T3);
        clear();

        Instant result = messages.findLastMessageAtByChannelId(channel.getId());

        assertThat(result).isEqualTo(T3);
    }

    @Test
    @DisplayName("메시지가 없으면 최근 메시지 시각은 null이다")
    void findLastMessageAtByChannelId_returnsNull() {
        Instant result = messages.findLastMessageAtByChannelId(emptyChannel.getId());

        assertThat(result).isNull();
    }

    // Auditing이 넣은 생성 시각을 네이티브 SQL로 고정해 순서를 결정적으로 만든다.
    private Message saveMessage(Instant createdAt) {
        Message message = messages.saveAndFlush(
                new Message("내용", author, channel, List.of()));
        UUID id = message.getId();
        entityManager.createNativeQuery(
                        "UPDATE messages SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", id)
                .executeUpdate();
        return message;
    }

    private PageRequest page(int size) {
        return PageRequest.of(0, size, SORT);
    }

    private void clear() {
        entityManager.flush();
        entityManager.clear();
    }
}