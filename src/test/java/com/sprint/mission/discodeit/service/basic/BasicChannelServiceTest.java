package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicChannelServiceTest {

  @Mock
  private ChannelRepository channelRepository;
  @Mock
  private ReadStatusRepository readStatusRepository;
  @Mock
  private MessageRepository messageRepository;
  @Mock
  private UserRepository userRepository;
  @Mock
  private ChannelMapper channelMapper;

  @InjectMocks
  private BasicChannelService channelService;

  @Test
  @DisplayName("공개 채널 생성 성공")
  void createPublic_success() {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");
    ChannelDto expected = channelDto(UUID.randomUUID(), ChannelType.PUBLIC, "공지");
    given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

    // when
    ChannelDto result = channelService.create(request);

    // then
    assertThat(result).isEqualTo(expected);
    then(channelRepository).should().save(any(Channel.class));
  }

  @Test
  @DisplayName("공개 채널 생성 실패 - 저장 중 DB 오류가 나면 예외가 그대로 전달된다")
  void createPublic_fail_saveError() {
    // given
    PublicChannelCreateRequest request = new PublicChannelCreateRequest("공지", "공지 채널");
    given(channelRepository.save(any(Channel.class)))
        .willThrow(new DataIntegrityViolationException("DB 오류"));

    // when & then
    assertThatThrownBy(() -> channelService.create(request))
        .isInstanceOf(DataIntegrityViolationException.class);
    then(channelMapper).should(never()).toDto(any(Channel.class));
  }

  @Test
  @DisplayName("비공개 채널 생성 성공 - 참여자 수만큼 읽음 상태를 만든다")
  void createPrivate_success() {
    // given
    List<UUID> participantIds = List.of(UUID.randomUUID(), UUID.randomUUID());
    PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(participantIds);
    ChannelDto expected = channelDto(UUID.randomUUID(), ChannelType.PRIVATE, null);
    given(userRepository.findAllById(participantIds)).willReturn(List.of(
        new User("user1", "user1@test.com", "password", null),
        new User("user2", "user2@test.com", "password", null)
    ));
    given(readStatusRepository.saveAll(anyList())).willAnswer(invocation -> {
      List<ReadStatus> readStatuses = invocation.getArgument(0);
      assertThat(readStatuses).hasSize(2);
      return readStatuses;
    });
    given(channelMapper.toDto(any(Channel.class))).willReturn(expected);

    // when
    ChannelDto result = channelService.create(request);

    // then
    assertThat(result).isEqualTo(expected);
    then(channelRepository).should().save(any(Channel.class));
    then(readStatusRepository).should().saveAll(anyList());
  }

  @Test
  @DisplayName("비공개 채널 생성 실패 - 읽음 상태 저장 중 DB 오류가 나면 예외가 그대로 전달된다")
  void createPrivate_fail_saveError() {
    // given
    List<UUID> participantIds = List.of(UUID.randomUUID());
    PrivateChannelCreateRequest request = new PrivateChannelCreateRequest(participantIds);
    given(userRepository.findAllById(participantIds)).willReturn(List.of(
        new User("user1", "user1@test.com", "password", null)
    ));
    given(readStatusRepository.saveAll(anyList()))
        .willThrow(new DataIntegrityViolationException("DB 오류"));

    // when & then
    assertThatThrownBy(() -> channelService.create(request))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  @DisplayName("채널 수정 성공")
  void update_success() {
    // given
    UUID channelId = UUID.randomUUID();
    Channel channel = new Channel(ChannelType.PUBLIC, "이전 이름", "이전 설명");
    PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");
    ChannelDto expected = channelDto(channelId, ChannelType.PUBLIC, "새 이름");
    given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
    given(channelMapper.toDto(channel)).willReturn(expected);

    // when
    ChannelDto result = channelService.update(channelId, request);

    // then
    assertThat(result).isEqualTo(expected);
    assertThat(channel.getName()).isEqualTo("새 이름");
    assertThat(channel.getDescription()).isEqualTo("새 설명");
  }

  @Test
  @DisplayName("채널 수정 실패 - 비공개 채널은 수정할 수 없다")
  void update_fail_privateChannel() {
    // given
    UUID channelId = UUID.randomUUID();
    Channel channel = new Channel(ChannelType.PRIVATE, null, null);
    PublicChannelUpdateRequest request = new PublicChannelUpdateRequest("새 이름", "새 설명");
    given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));

    // when & then
    assertThatThrownBy(() -> channelService.update(channelId, request))
        .isInstanceOf(PrivateChannelUpdateException.class);
  }

  @Test
  @DisplayName("채널 삭제 성공 - 메시지와 읽음 상태도 함께 삭제한다")
  void delete_success() {
    // given
    UUID channelId = UUID.randomUUID();
    given(channelRepository.existsById(channelId)).willReturn(true);

    // when
    channelService.delete(channelId);

    // then
    then(messageRepository).should().deleteAllByChannelId(channelId);
    then(readStatusRepository).should().deleteAllByChannelId(channelId);
    then(channelRepository).should().deleteById(channelId);
  }

  @Test
  @DisplayName("채널 삭제 실패 - 존재하지 않는 채널")
  void delete_fail_channelNotFound() {
    // given
    UUID channelId = UUID.randomUUID();
    given(channelRepository.existsById(channelId)).willReturn(false);

    // when & then
    assertThatThrownBy(() -> channelService.delete(channelId))
        .isInstanceOf(ChannelNotFoundException.class);
    then(channelRepository).should(never()).deleteById(channelId);
  }

  @Test
  @DisplayName("사용자의 채널 목록 조회 성공 - 공개 채널과 참여 중인 비공개 채널을 조회한다")
  void findAllByUserId_success() {
    // given
    UUID userId = UUID.randomUUID();
    UUID privateChannelId = UUID.randomUUID();
    User user = new User("jiseop", "jiseop@test.com", "password", null);
    Channel publicChannel = new Channel(ChannelType.PUBLIC, "공지", null);
    Channel privateChannel = new Channel(ChannelType.PRIVATE, null, null);
    // id는 DB에 저장할 때 만들어지므로 테스트에서는 직접 넣어 준다
    ReflectionTestUtils.setField(privateChannel, "id", privateChannelId);

    given(readStatusRepository.findAllByUserId(userId))
        .willReturn(List.of(new ReadStatus(user, privateChannel, Instant.now())));
    given(channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of(privateChannelId)))
        .willReturn(List.of(publicChannel, privateChannel));
    given(channelMapper.toDto(any(Channel.class)))
        .willReturn(channelDto(UUID.randomUUID(), ChannelType.PUBLIC, "공지"));

    // when
    List<ChannelDto> result = channelService.findAllByUserId(userId);

    // then
    assertThat(result).hasSize(2);
  }

  @Test
  @DisplayName("사용자의 채널 목록 조회 - 볼 수 있는 채널이 없으면 빈 목록을 반환한다")
  void findAllByUserId_empty() {
    // given
    UUID userId = UUID.randomUUID();
    given(readStatusRepository.findAllByUserId(userId)).willReturn(List.of());
    given(channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, List.of()))
        .willReturn(List.of());

    // when
    List<ChannelDto> result = channelService.findAllByUserId(userId);

    // then
    assertThat(result).isEmpty();
  }

  private ChannelDto channelDto(UUID id, ChannelType type, String name) {
    return new ChannelDto(id, type, name, null, List.of(), Instant.now());
  }
}
