package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusAlreadyExistException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReadStatusServiceTest {

  @Mock
  private ReadStatusRepository repository;

  @Mock
  private UserRepository userRepository;

  @Mock
  private ChannelRepository channelRepository;

  @Mock
  private ReadStatusMapper mapper;

  @InjectMocks
  private ReadStatusService service;

  private UUID userId;
  private UUID channelId;
  private UUID readStatusId;
  private User user;
  private Channel channel;
  private ReadStatus readStatus;
  private Instant lastReadAt;

  @BeforeEach
  void setUp() {
    userId = UUID.randomUUID();
    channelId = UUID.randomUUID();
    readStatusId = UUID.randomUUID();
    lastReadAt = Instant.now();

    user = new User(
        "tester",
        "tester@example.com",
        "password"
    );

    channel = new Channel(
        ChannelType.PUBLIC,
        "general",
        "공개 채널"
    );

    readStatus = new ReadStatus(
        user,
        channel,
        lastReadAt
    );

    ReflectionTestUtils.setField(user, "id", userId);
    ReflectionTestUtils.setField(channel, "id", channelId);
    ReflectionTestUtils.setField(
        readStatus,
        "id",
        readStatusId
    );
  }

  @Test
  void 읽음상태목록조회_성공() {
    ReadStatusDto expected = new ReadStatusDto(
        readStatusId,
        userId,
        channelId,
        lastReadAt
    );

    given(repository.findAllByUser_Id(userId))
        .willReturn(List.of(readStatus));

    given(mapper.toDto(readStatus))
        .willReturn(expected);

    List<ReadStatusDto> result =
        service.findAllByUserId(userId);

    assertThat(result).containsExactly(expected);

    verify(repository).findAllByUser_Id(userId);
  }

  @Test
  void 읽음상태목록조회_실패_사용자ID누락() {
    assertThatThrownBy(() ->
        service.findAllByUserId(null)
    ).isInstanceOf(InvalidRequestException.class);

    verifyNoInteractions(repository);
  }

  @Test
  void 읽음상태생성_성공() {
    ReadStatusCreateRequest request =
        new ReadStatusCreateRequest(
            userId,
            channelId,
            lastReadAt
        );

    ReadStatusDto expected = new ReadStatusDto(
        readStatusId,
        userId,
        channelId,
        lastReadAt
    );

    given(userRepository.findById(userId))
        .willReturn(Optional.of(user));

    given(channelRepository.findById(channelId))
        .willReturn(Optional.of(channel));

    given(repository.save(any(ReadStatus.class)))
        .willAnswer(invocation -> {
          ReadStatus status = invocation.getArgument(0);

          ReflectionTestUtils.setField(
              status,
              "id",
              readStatusId
          );

          return status;
        });

    given(mapper.toDto(any(ReadStatus.class)))
        .willReturn(expected);

    ReadStatusDto result = service.create(request);

    ArgumentCaptor<ReadStatus> captor =
        ArgumentCaptor.forClass(ReadStatus.class);

    verify(repository).save(captor.capture());

    assertThat(captor.getValue().getUser()).isEqualTo(user);
    assertThat(captor.getValue().getChannel()).isEqualTo(channel);
    assertThat(captor.getValue().getLastReadAt())
        .isEqualTo(lastReadAt);

    assertThat(result).isEqualTo(expected);
  }

  @Test
  void 읽음상태생성_실패_중복상태() {
    ReadStatusCreateRequest request =
        new ReadStatusCreateRequest(
            userId,
            channelId,
            lastReadAt
        );

    given(repository.existsByUser_IdAndChannel_Id(
        userId,
        channelId
    )).willReturn(true);

    assertThatThrownBy(() ->
        service.create(request)
    ).isInstanceOf(ReadStatusAlreadyExistException.class);
  }

  @Test
  void 읽음상태수정_성공() {
    Instant newLastReadAt = lastReadAt.plusSeconds(60);

    ReadStatusUpdateRequest request =
        new ReadStatusUpdateRequest(newLastReadAt);

    ReadStatusDto expected = new ReadStatusDto(
        readStatusId,
        userId,
        channelId,
        newLastReadAt
    );

    given(repository.findById(readStatusId))
        .willReturn(Optional.of(readStatus));

    given(mapper.toDto(readStatus))
        .willReturn(expected);

    ReadStatusDto result = service.update(
        readStatusId,
        request
    );

    assertThat(readStatus.getLastReadAt())
        .isEqualTo(newLastReadAt);

    assertThat(result).isEqualTo(expected);
  }

  @Test
  void 읽음상태수정_실패_없는읽음상태() {
    ReadStatusUpdateRequest request =
        new ReadStatusUpdateRequest(Instant.now());

    given(repository.findById(readStatusId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() ->
        service.update(readStatusId, request)
    ).isInstanceOf(ReadStatusNotFoundException.class);
  }
}