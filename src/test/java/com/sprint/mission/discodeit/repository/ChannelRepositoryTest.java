package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@EnableJpaAuditing
@ActiveProfiles("test")
class ChannelRepositoryTest {

  @Autowired
  private ChannelRepository channelRepository;
  @Autowired
  private TestEntityManager entityManager;

  @Test
  @DisplayName("채널 목록 조회 성공 - 공개 채널과 내가 참여한 비공개 채널만 조회한다")
  void findAllByTypeOrIdIn_success() {
    // given
    Channel publicChannel = channelRepository.save(
        new Channel(ChannelType.PUBLIC, "공지", "공지 채널"));
    Channel myPrivateChannel = channelRepository.save(
        new Channel(ChannelType.PRIVATE, null, null));
    Channel otherPrivateChannel = channelRepository.save(
        new Channel(ChannelType.PRIVATE, null, null));
    entityManager.flush();
    entityManager.clear();

    // when
    List<Channel> result = channelRepository.findAllByTypeOrIdIn(
        ChannelType.PUBLIC, List.of(myPrivateChannel.getId()));

    // then
    assertThat(result).extracting(Channel::getId)
        .containsExactlyInAnyOrder(publicChannel.getId(), myPrivateChannel.getId())
        .doesNotContain(otherPrivateChannel.getId());
  }

  @Test
  @DisplayName("채널 목록 조회 실패 - 조건에 맞는 채널이 없으면 비어 있다")
  void findAllByTypeOrIdIn_empty() {
    // given
    channelRepository.save(new Channel(ChannelType.PRIVATE, null, null));
    entityManager.flush();
    entityManager.clear();

    // when
    List<Channel> result = channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of());

    // then
    assertThat(result).isEmpty();
  }
}
