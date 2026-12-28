package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.InvalidChannelOperationException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ChannelServiceTest {

  @Mock
  private ChannelRepository channelRepository;

  @Mock
  private UserRepository userRepository;

  @Mock
  private ReadStatusRepository readStatusRepository;

  @Mock
  private MessageRepository messageRepository;

  @Mock
  private MessageService messageService;

  @Mock
  private ChannelMapper mapper;

  @Mock
  private UserMapper userMapper;

  @InjectMocks
  private ChannelService service;

  @Test
  void 공개채널생성_성공() {
    given(channelRepository.save(any(Channel.class)))
        .willAnswer(invocation -> {
          Channel channel = invocation.getArgument(0);

          ReflectionTestUtils.setField(
              channel,
              "id",
              UUID.randomUUID()
          );

          return channel;
        });

    service.createPublic(
        new PublicChannelCreateRequest(
            "general",
            "공개 채널"
        )
    );

    verify(channelRepository).save(any(Channel.class));
  }

  @Test
  void 공개채널생성_실패_빈이름() {
    assertThatThrownBy(() ->
        service.createPublic(
            new PublicChannelCreateRequest("", "설명")
        )
    ).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void 비공개채널생성_성공() {
    UUID userId = UUID.randomUUID();

    User user = new User(
        "tester",
        "tester@example.com",
        "password"
    );

    given(userRepository.findById(userId))
        .willReturn(Optional.of(user));

    given(channelRepository.save(any(Channel.class)))
        .willAnswer(invocation -> {
          Channel channel = invocation.getArgument(0);

          ReflectionTestUtils.setField(
              channel,
              "id",
              UUID.randomUUID()
          );

          return channel;
        });

    service.createPrivate(
        new PrivateChannelCreateRequest(List.of(userId))
    );

    verify(readStatusRepository).save(any());
  }

  @Test
  void 비공개채널생성_실패_없는사용자() {
    UUID userId = UUID.randomUUID();

    given(channelRepository.save(any(Channel.class)))
        .willAnswer(invocation -> {
          Channel channel = invocation.getArgument(0);

          ReflectionTestUtils.setField(
              channel,
              "id",
              UUID.randomUUID()
          );

          return channel;
        });

    given(userRepository.findById(userId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() ->
        service.createPrivate(
            new PrivateChannelCreateRequest(List.of(userId))
        )
    ).isInstanceOf(UserNotFoundException.class);
  }

  @Test
  void 채널수정_성공() {
    UUID channelId = UUID.randomUUID();

    Channel channel = new Channel(
        ChannelType.PUBLIC,
        "old",
        "old description"
    );

    ReflectionTestUtils.setField(
        channel,
        "id",
        channelId
    );

    given(channelRepository.findById(channelId))
        .willReturn(Optional.of(channel));

    service.update(
        channelId,
        new PublicChannelUpdateRequest(
            "new",
            "new description"
        )
    );

    assertThat(channel.getName()).isEqualTo("new");
  }

  @Test
  void 채널수정_실패_비공개채널() {
    UUID channelId = UUID.randomUUID();

    Channel channel = new Channel(
        ChannelType.PRIVATE,
        null,
        null
    );

    given(channelRepository.findById(channelId))
        .willReturn(Optional.of(channel));

    assertThatThrownBy(() ->
        service.update(
            channelId,
            new PublicChannelUpdateRequest("new", null)
        )
    ).isInstanceOf(InvalidChannelOperationException.class);
  }

  @Test
  void 채널삭제_성공() {
    UUID channelId = UUID.randomUUID();

    Channel channel = new Channel(
        ChannelType.PUBLIC,
        "general",
        null
    );

    given(channelRepository.findById(channelId))
        .willReturn(Optional.of(channel));

    service.delete(channelId);

    verify(messageService).deleteAllByChannel(channelId);
    verify(channelRepository).delete(channel);
  }

  @Test
  void 채널삭제_실패_없는채널() {
    UUID channelId = UUID.randomUUID();

    given(channelRepository.findById(channelId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() ->
        service.delete(channelId)
    ).isInstanceOf(ChannelNotFoundException.class);
  }

  @Test
  void 사용자별채널조회_성공_빈결과() {
    UUID userId = UUID.randomUUID();

    given(userRepository.existsById(userId))
        .willReturn(true);

    given(channelRepository.findAccessible(
        userId,
        ChannelType.PUBLIC
    )).willReturn(List.of());

    assertThat(service.findAll(userId)).isEmpty();
  }

  @Test
  void 사용자별채널조회_실패_없는사용자() {
    UUID userId = UUID.randomUUID();

    given(userRepository.existsById(userId))
        .willReturn(false);

    assertThatThrownBy(() ->
        service.findAll(userId)
    ).isInstanceOf(UserNotFoundException.class);
  }
}