package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.data.ReadStatusDto;
import com.sprint.mission.discodeit.dto.request.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicReadStatusServiceTest {

    private static final Instant READ_AT = Instant.parse("2025-01-01T00:00:00Z");

    @Mock
    private ReadStatusRepository readStatusRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ChannelRepository channelRepository;
    @Mock
    private ReadStatusMapper readStatusMapper;

    @InjectMocks
    private BasicReadStatusService readStatusService;

    private final UUID readStatusId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final User user = new User("woody", "woody@test.com", "password", null);
    private final Channel channel = new Channel(ChannelType.PUBLIC, "공지", "공지 채널");
    private final ReadStatusCreateRequest createRequest =
            new ReadStatusCreateRequest(userId, channelId, READ_AT);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(user, "id", userId);
        ReflectionTestUtils.setField(channel, "id", channelId);
    }

    @Test
    @DisplayName("create 성공: 읽음 상태가 없으면 새로 저장한다")
    void create_success() {
        // given
        ReadStatus saved = new ReadStatus(user, channel, READ_AT);
        ReadStatusDto expected = readStatusDto(READ_AT);
        given(userRepository.findById(userId)).willReturn(Optional.of(user));
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(readStatusRepository.findByUserIdAndChannelId(userId, channelId))
                .willReturn(Optional.empty());
        given(readStatusRepository.save(any(ReadStatus.class))).willReturn(saved);
        given(readStatusMapper.toDto(saved)).willReturn(expected);

        // when
        ReadStatusDto result = readStatusService.create(createRequest);

        // then
        assertThat(result).isEqualTo(expected);
    }

    @Test
    @DisplayName("create 성공: 읽음 상태가 이미 있으면 저장하지 않고 기존 값을 반환한다")
    void create_alreadyExists_returnsExisting() {
        // given
        ReadStatus existing = new ReadStatus(user, channel, READ_AT);
        ReadStatusDto expected = readStatusDto(READ_AT);
        given(userRepository.findById(userId)).willReturn(Optional.of(user));
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(readStatusRepository.findByUserIdAndChannelId(userId, channelId))
                .willReturn(Optional.of(existing));
        given(readStatusMapper.toDto(existing)).willReturn(expected);

        // when
        ReadStatusDto result = readStatusService.create(createRequest);

        // then
        assertThat(result).isEqualTo(expected);
        then(readStatusRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("create 실패: 존재하지 않는 사용자면 예외가 발생한다")
    void create_userNotFound_fail() {
        // given
        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> readStatusService.create(createRequest))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("create 실패: 존재하지 않는 채널이면 예외가 발생한다")
    void create_channelNotFound_fail() {
        // given
        given(userRepository.findById(userId)).willReturn(Optional.of(user));
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> readStatusService.create(createRequest))
                .isInstanceOf(ChannelNotFoundException.class);
    }

    @Test
    @DisplayName("findAllByUserId 성공: 사용자의 읽음 상태 목록을 조회한다")
    void findAllByUserId_success() {
        // given
        ReadStatus readStatus = new ReadStatus(user, channel, READ_AT);
        ReadStatusDto expected = readStatusDto(READ_AT);
        given(readStatusRepository.findAllByUserId(userId)).willReturn(List.of(readStatus));
        given(readStatusMapper.toDto(readStatus)).willReturn(expected);

        // when & then
        assertThat(readStatusService.findAllByUserId(userId)).containsExactly(expected);
    }

    @Test
    @DisplayName("update 성공: 마지막으로 읽은 시각을 변경한다")
    void update_success() {
        // given
        Instant newReadAt = READ_AT.plusSeconds(60);
        ReadStatus readStatus = new ReadStatus(user, channel, READ_AT);
        ReadStatusDto expected = readStatusDto(newReadAt);
        given(readStatusRepository.findById(readStatusId)).willReturn(Optional.of(readStatus));
        given(readStatusMapper.toDto(readStatus)).willReturn(expected);

        // when
        ReadStatusDto result =
                readStatusService.update(readStatusId, new ReadStatusUpdateRequest(newReadAt));

        // then
        assertThat(result).isEqualTo(expected);
        assertThat(readStatus.getLastReadAt()).isEqualTo(newReadAt);
    }

    @Test
    @DisplayName("update 실패: 존재하지 않는 읽음 상태면 예외가 발생한다")
    void update_notFound_fail() {
        // given
        given(readStatusRepository.findById(readStatusId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(
                () -> readStatusService.update(readStatusId, new ReadStatusUpdateRequest(READ_AT)))
                .isInstanceOf(ReadStatusNotFoundException.class);
    }

    private ReadStatusDto readStatusDto(Instant lastReadAt) {
        return new ReadStatusDto(readStatusId, userId, channelId, lastReadAt);
    }
}