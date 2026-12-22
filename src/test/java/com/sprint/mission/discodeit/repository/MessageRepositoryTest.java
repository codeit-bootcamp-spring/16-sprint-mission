package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@EnableJpaAuditing
@ActiveProfiles("test")
// application-test.yaml의 H2 설정이 기본 임베디드 DB로 교체되지 않게 한다.
@AutoConfigureTestDatabase(replace = Replace.NONE)
class MessageRepositoryTest {

    private static final Instant BASE_TIME = Instant.parse("2025-01-01T00:00:00Z");
    private static final Pageable LATEST_TWO =
            PageRequest.of(0, 2, Sort.by(Direction.DESC, "createdAt"));

    @Autowired
    private MessageRepository messageRepository;
    @Autowired
    private TestEntityManager em;

    private User author;
    private Channel channel;
    private Channel otherChannel;

    @BeforeEach
    void setUp() {
        author = new User("woody", "woody@test.com", "password", null);
        new UserStatus(author, Instant.now());
        em.persist(author);
        channel = em.persist(new Channel(ChannelType.PUBLIC, "공지", "공지 채널"));
        otherChannel = em.persist(new Channel(ChannelType.PUBLIC, "자유", "자유 채널"));
    }

    @Test
    @DisplayName("findAllByChannelIdWithAuthor 성공: 최신순으로 페이지 크기만큼 작성자와 함께 조회한다")
    void findAllByChannelIdWithAuthor_firstPage() {
        // given
        saveMessage(channel, "1", 1);
        saveMessage(channel, "2", 2);
        saveMessage(channel, "3", 3);
        saveMessage(otherChannel, "다른 채널", 4);
        em.clear();

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(channel.getId(),
                BASE_TIME.plusSeconds(10), LATEST_TWO);

        // then
        assertThat(result.getContent()).extracting(Message::getContent).containsExactly("3", "2");
        assertThat(result.hasNext()).isTrue();
        assertThat(Hibernate.isInitialized(result.getContent().get(0).getAuthor())).isTrue();
    }

    @Test
    @DisplayName("findAllByChannelIdWithAuthor 성공: 커서보다 이전에 생성된 메시지만 조회한다")
    void findAllByChannelIdWithAuthor_nextPage() {
        // given
        saveMessage(channel, "1", 1);
        saveMessage(channel, "2", 2);
        saveMessage(channel, "3", 3);
        em.clear();

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(channel.getId(),
                BASE_TIME.plusSeconds(2), LATEST_TWO);

        // then
        assertThat(result.getContent()).extracting(Message::getContent).containsExactly("1");
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("findAllByChannelIdWithAuthor 실패: 메시지가 없는 채널이면 빈 페이지를 반환한다")
    void findAllByChannelIdWithAuthor_notFound() {
        // given
        saveMessage(otherChannel, "다른 채널", 1);
        em.clear();

        // when
        Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(channel.getId(),
                BASE_TIME.plusSeconds(10), LATEST_TWO);

        // then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("findLastMessageAtByChannelId 성공: 가장 최근 메시지의 생성 시각을 조회한다")
    void findLastMessageAtByChannelId_success() {
        // given
        saveMessage(channel, "1", 1);
        saveMessage(channel, "2", 2);
        em.clear();

        // when & then
        assertThat(messageRepository.findLastMessageAtByChannelId(channel.getId()))
                .contains(BASE_TIME.plusSeconds(2));
    }

    @Test
    @DisplayName("findLastMessageAtByChannelId 실패: 메시지가 없으면 빈 값을 반환한다")
    void findLastMessageAtByChannelId_notFound() {
        assertThat(messageRepository.findLastMessageAtByChannelId(UUID.randomUUID())).isEmpty();
    }

    @Test
    @DisplayName("deleteAllByChannelId 성공: 해당 채널의 메시지만 삭제한다")
    void deleteAllByChannelId_success() {
        // given
        saveMessage(channel, "1", 1);
        saveMessage(channel, "2", 2);
        saveMessage(otherChannel, "다른 채널", 3);
        em.clear();

        // when
        messageRepository.deleteAllByChannelId(channel.getId());
        em.flush();
        em.clear();

        // then
        List<Message> remaining = messageRepository.findAll();
        assertThat(remaining).extracting(Message::getContent).containsExactly("다른 채널");
    }

    // createdAt은 Auditing이 저장 시점으로 채우므로, 순서를 고정하기 위해 저장 후 직접 덮어쓴다.
    private void saveMessage(Channel channel, String content, long secondsAfterBase) {
        Message message = em.persist(new Message(content, channel, author, List.of()));
        em.flush();
        em.getEntityManager()
                .createNativeQuery("UPDATE messages SET created_at = :createdAt WHERE id = :id")
                .setParameter("createdAt", BASE_TIME.plusSeconds(secondsAfterBase))
                .setParameter("id", message.getId())
                .executeUpdate();
    }
}