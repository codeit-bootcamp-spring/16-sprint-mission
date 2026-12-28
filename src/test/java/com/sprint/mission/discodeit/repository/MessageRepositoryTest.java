package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MessageRepositoryTest {

    private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    MessageRepository messageRepository;
    @Autowired
    TestEntityManager em;

    private User author;
    private Channel channel;
    private Channel otherChannel;

    @BeforeEach
    void setUp() {
        author = new User("tester", "test@test.com", "password123", null);
        new UserStatus(author, Instant.now());
        em.persist(author);
        channel = em.persist(new Channel(ChannelType.PUBLIC, "channel", "공용 채널입니다."));
        otherChannel = em.persist(new Channel(ChannelType.PUBLIC, "other", "다른 채널입니다."));
    }

    // 메세지를 저장한 뒤 생성 시각을 원하는 값으로 바꾸는 도우미 메서드
    private void saveMessage(String content, Channel channel, Instant createdAt) {
        Message message = em.persistAndFlush(new Message(content, channel, author, List.of()));
        em.getEntityManager()
                .createNativeQuery("UPDATE messages SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", message.getId())
                .executeUpdate();
    }

    private Pageable pageOf(int size) {
        return PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Test
    @DisplayName("메세지 목록 조회 성공 테스트 - 최신순으로 페이지 크기만큼 조회")
    void findAllByChannelIdFirstPage() {
        // given
        saveMessage("첫 번째", channel, BASE_TIME.plusSeconds(10));
        saveMessage("두 번째", channel, BASE_TIME.plusSeconds(20));
        saveMessage("세 번째", channel, BASE_TIME.plusSeconds(30));
        saveMessage("다른 채널", otherChannel, BASE_TIME.plusSeconds(40));
        em.clear();

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(
                channel.getId(), BASE_TIME.plusSeconds(100), pageOf(2));

        // then
        assertThat(result.getContent())
                .extracting(Message::getContent)
                .containsExactly("세 번째", "두 번째");
        assertThat(result.hasNext()).isTrue();
        assertThat(Hibernate.isInitialized(result.getContent().get(0).getAuthor())).isTrue();
    }

    @Test
    @DisplayName("메세지 목록 조회 성공 테스트 - 커서보다 오래된 메세지만 조회")
    void findAllByChannelIdNextPage() {
        // given
        saveMessage("첫 번째", channel, BASE_TIME.plusSeconds(10));
        saveMessage("두 번째", channel, BASE_TIME.plusSeconds(20));
        saveMessage("세 번째", channel, BASE_TIME.plusSeconds(30));
        em.clear();

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(
                channel.getId(), BASE_TIME.plusSeconds(20), pageOf(2));

        // then
        assertThat(result.getContent())
                .extracting(Message::getContent)
                .containsExactly("첫 번째");
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("메세지 목록 조회 실패 테스트 - 채널에 메세지가 없음")
    void findAllByChannelIdEmpty() {
        // given
        saveMessage("다른 채널", otherChannel, BASE_TIME.plusSeconds(10));
        em.clear();

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(
                channel.getId(), BASE_TIME.plusSeconds(100), pageOf(2));

        // then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("마지막 메세지 시각 조회 성공 테스트")
    void findLastMessageAtSuccess() {
        // given
        saveMessage("최근", channel, BASE_TIME.plusSeconds(20));
        saveMessage("이전", channel, BASE_TIME.plusSeconds(10));
        saveMessage("다른 채널", otherChannel, BASE_TIME.plusSeconds(30));
        em.clear();

        // when
        Optional<Instant> result =
                messageRepository.findLastMessageAtByChannelId(channel.getId());

        // then
        assertThat(result).contains(BASE_TIME.plusSeconds(20));
    }

    @Test
    @DisplayName("마지막 메세지 시각 조회 실패 테스트 - 채널에 메세지가 없음")
    void findLastMessageAtEmpty() {
        // when
        Optional<Instant> result =
                messageRepository.findLastMessageAtByChannelId(channel.getId());

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("채널별 메세지 삭제 성공 테스트 - 다른 채널의 메세지는 유지")
    void deleteAllByChannelIdSuccess() {
        // given
        saveMessage("삭제 대상", channel, BASE_TIME.plusSeconds(10));
        saveMessage("유지 대상", otherChannel, BASE_TIME.plusSeconds(20));
        em.clear();

        // when
        messageRepository.deleteAllByChannelId(channel.getId());
        em.flush();
        em.clear();

        // then
        assertThat(messageRepository.findAll())
                .extracting(Message::getContent)
                .containsExactly("유지 대상");
    }
}