package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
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
class MessageRepositoryTest {

  private static final Instant BASE_TIME = Instant.parse("2026-01-01T00:00:00Z");

  @Autowired
  private MessageRepository messageRepository;
  @Autowired
  private TestEntityManager entityManager;

  private Channel channel;
  private User author;

  @BeforeEach
  void setUp() {
    channel = entityManager.persist(new Channel(ChannelType.PUBLIC, "공지", null));
    author = new User("jiseop", "jiseop@test.com", "password", null);
    new UserStatus(author, Instant.now());
    entityManager.persist(author);
  }

  @Test
  @DisplayName("메시지 페이징 조회 성공 - 최신순으로 정렬하고 다음 페이지가 있는지 알려준다")
  void findAllByChannelIdWithAuthor_firstPage() {
    // given
    saveMessage("첫 번째", 1);
    saveMessage("두 번째", 2);
    saveMessage("세 번째", 3);
    Pageable pageable = PageRequest.of(0, 2, Sort.by(Direction.DESC, "createdAt"));

    // when
    Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(
        channel.getId(), BASE_TIME.plusSeconds(100), pageable);

    // then
    assertThat(result.getContent()).extracting(Message::getContent)
        .containsExactly("세 번째", "두 번째");
    assertThat(result.hasNext()).isTrue();
  }

  @Test
  @DisplayName("메시지 페이징 조회 성공 - 커서보다 오래된 메시지만 조회한다")
  void findAllByChannelIdWithAuthor_withCursor() {
    // given
    saveMessage("첫 번째", 1);
    saveMessage("두 번째", 2);
    saveMessage("세 번째", 3);
    Pageable pageable = PageRequest.of(0, 2, Sort.by(Direction.DESC, "createdAt"));

    // when
    Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(
        channel.getId(), BASE_TIME.plusSeconds(2), pageable);

    // then
    assertThat(result.getContent()).extracting(Message::getContent)
        .containsExactly("첫 번째");
    assertThat(result.hasNext()).isFalse();
  }

  @Test
  @DisplayName("메시지 페이징 조회 실패 - 존재하지 않는 채널이면 비어 있다")
  void findAllByChannelIdWithAuthor_empty() {
    // given
    saveMessage("첫 번째", 1);
    Pageable pageable = PageRequest.of(0, 2, Sort.by(Direction.DESC, "createdAt"));

    // when
    Slice<Message> result = messageRepository.findAllByChannelIdWithAuthor(
        UUID.randomUUID(), BASE_TIME.plusSeconds(100), pageable);

    // then
    assertThat(result.getContent()).isEmpty();
    assertThat(result.hasNext()).isFalse();
  }

  @Test
  @DisplayName("마지막 메시지 시간 조회 성공")
  void findLastMessageAtByChannelId_success() {
    // given
    saveMessage("첫 번째", 1);
    saveMessage("두 번째", 2);

    // when
    Optional<Instant> result = messageRepository.findLastMessageAtByChannelId(channel.getId());

    // then
    assertThat(result).contains(BASE_TIME.plusSeconds(2));
  }

  @Test
  @DisplayName("마지막 메시지 시간 조회 실패 - 메시지가 없으면 비어 있다")
  void findLastMessageAtByChannelId_empty() {
    // when
    Optional<Instant> result = messageRepository.findLastMessageAtByChannelId(channel.getId());

    // then
    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("채널의 메시지 전체 삭제 - 다른 채널의 메시지는 남아 있다")
  void deleteAllByChannelId() {
    // given
    saveMessage("삭제될 메시지", 1);
    Channel otherChannel = entityManager.persist(new Channel(ChannelType.PUBLIC, "잡담", null));
    entityManager.persist(new Message("남을 메시지", otherChannel, author, List.of()));

    // when
    messageRepository.deleteAllByChannelId(channel.getId());
    entityManager.flush();
    entityManager.clear();

    // then
    assertThat(messageRepository.findAll()).extracting(Message::getContent)
        .containsExactly("남을 메시지");
  }

  // createdAt은 저장할 때 자동으로 현재 시간이 들어가므로,
  // 순서를 정확히 확인할 수 있도록 저장한 뒤 원하는 시간으로 바꿔 준다
  private void saveMessage(String content, int seconds) {
    Message message = entityManager.persist(new Message(content, channel, author, List.of()));
    entityManager.flush();
    entityManager.getEntityManager()
        .createNativeQuery("UPDATE messages SET created_at = :createdAt WHERE id = :id")
        .setParameter("createdAt", BASE_TIME.plusSeconds(seconds))
        .setParameter("id", message.getId())
        .executeUpdate();
    entityManager.clear();
  }
}
