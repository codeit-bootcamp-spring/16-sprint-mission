
package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
class ChannelRepositoryTest {

  @Autowired
  private ChannelRepository channelRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private ReadStatusRepository readStatusRepository;

  @Test
  void 공개채널목록조회_성공() {
    channelRepository.saveAndFlush(
        new Channel(
            ChannelType.PUBLIC,
            "general",
            null
        )
    );

    List<Channel> result =
        channelRepository.findAllByType(ChannelType.PUBLIC);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).getName()).isEqualTo("general");
  }

  @Test
  void 공개채널목록조회_비공개채널제외() {
    channelRepository.saveAndFlush(
        new Channel(
            ChannelType.PRIVATE,
            null,
            null
        )
    );

    assertThat(
        channelRepository.findAllByType(ChannelType.PUBLIC)
    ).isEmpty();
  }

  @Test
  void 접근가능채널조회_공개채널포함() {
    User user = userRepository.saveAndFlush(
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

    List<Channel> result =
        channelRepository.findAccessible(
            user.getId(),
            ChannelType.PUBLIC
        );

    assertThat(result)
        .extracting(Channel::getId)
        .contains(channel.getId());
  }

  @Test
  void 접근가능채널조회_미참여비공개채널제외() {
    User user = userRepository.saveAndFlush(
        new User(
            "tester",
            "tester@example.com",
            "password"
        )
    );

    channelRepository.saveAndFlush(
        new Channel(
            ChannelType.PRIVATE,
            null,
            null
        )
    );

    assertThat(
        channelRepository.findAccessible(
            user.getId(),
            ChannelType.PUBLIC
        )
    ).isEmpty();
  }

  @Test
  void 접근가능채널조회_참여비공개채널포함() {
    User user = userRepository.saveAndFlush(
        new User(
            "tester",
            "tester@example.com",
            "password"
        )
    );

    Channel channel = channelRepository.saveAndFlush(
        new Channel(
            ChannelType.PRIVATE,
            null,
            null
        )
    );

    readStatusRepository.saveAndFlush(
        new ReadStatus(
            user,
            channel,
            Instant.now()
        )
    );

    List<Channel> result =
        channelRepository.findAccessible(
            user.getId(),
            ChannelType.PUBLIC
        );

    assertThat(result)
        .extracting(Channel::getId)
        .contains(channel.getId());
  }
}
