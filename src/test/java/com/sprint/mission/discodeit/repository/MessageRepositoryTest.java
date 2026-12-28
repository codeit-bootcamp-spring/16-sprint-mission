package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class MessageRepositoryTest {

  @Autowired
  private MessageRepository messageRepository;

  @Autowired
  private ChannelRepository channelRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private EntityManager entityManager;

  private UUID channelId;

  private final Instant createdAt =
      Instant.parse("2026-12-01T10:00:00Z");

  @BeforeEach
  void setUp() {
    User author = userRepository.saveAndFlush(
        new User(
            "tester",
            "tester@example.com",
            "password"
        )
    );

    Channel channel = channelRepository.saveAndFlush(
        new Channel(
            ChannelType.PUBLIC,
            "general",
            null
        )
    );

    channelId = channel.getId();

    messageRepository.save(
        new Message("first", channel, author)
    );

    messageRepository.save(
        new Message("second", channel, author)
    );

    messageRepository.flush();

    // 두 메시지가 동일한 생성 시각을 갖도록 설정한다.
    entityManager.createNativeQuery(
            """
            UPDATE messages
            SET created_at = :createdAt
            WHERE channel_id = :channelId
            """
        )
        .setParameter(
            "createdAt",
            Timestamp.from(createdAt)
        )
        .setParameter("channelId", channelId)
        .executeUpdate();

    entityManager.flush();
    entityManager.clear();
  }

  @Test
  void 메시지조회_첫페이지_성공() {
    Slice<Message> result =
        messageRepository.findByChannel_Id(
            channelId,
            pageable(Sort.Direction.DESC)
        );

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.hasNext()).isTrue();
  }

  @Test
  void 복합커서_내림차순_동일시각누락방지() {
    Slice<Message> firstPage =
        messageRepository.findByChannel_Id(
            channelId,
            pageable(Sort.Direction.DESC)
        );

    Message lastMessage = firstPage.getContent().get(0);

    Slice<Message> nextPage =
        messageRepository.findNextPageDesc(
            channelId,
            lastMessage.getCreatedAt(),
            lastMessage.getId(),
            pageable(Sort.Direction.DESC)
        );

    assertThat(nextPage.getContent()).hasSize(1);

    assertThat(nextPage.getContent().get(0).getId())
        .isNotEqualTo(lastMessage.getId());
  }

  @Test
  void 복합커서_오름차순_동일시각누락방지() {
    Slice<Message> firstPage =
        messageRepository.findByChannel_Id(
            channelId,
            pageable(Sort.Direction.ASC)
        );

    Message lastMessage = firstPage.getContent().get(0);

    Slice<Message> nextPage =
        messageRepository.findNextPageAsc(
            channelId,
            lastMessage.getCreatedAt(),
            lastMessage.getId(),
            pageable(Sort.Direction.ASC)
        );

    assertThat(nextPage.getContent()).hasSize(1);

    assertThat(nextPage.getContent().get(0).getId())
        .isNotEqualTo(lastMessage.getId());
  }

  @Test
  void 메시지조회_존재하지않는채널_빈결과() {
    Slice<Message> result =
        messageRepository.findByChannel_Id(
            UUID.randomUUID(),
            pageable(Sort.Direction.DESC)
        );

    assertThat(result).isEmpty();
  }

  @Test
  void 복합커서_범위에데이터가없으면빈결과() {
    Slice<Message> result =
        messageRepository.findNextPageDesc(
            channelId,
            Instant.parse("2000-01-01T00:00:00Z"),
            UUID.randomUUID(),
            pageable(Sort.Direction.DESC)
        );

    assertThat(result).isEmpty();
  }

  private PageRequest pageable(Sort.Direction direction) {
    return PageRequest.of(
        0,
        1,
        Sort.by(
            new Sort.Order(direction, "createdAt"),
            new Sort.Order(direction, "id")
        )
    );
  }
}