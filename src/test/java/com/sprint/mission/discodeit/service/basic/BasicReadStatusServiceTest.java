package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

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
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class BasicReadStatusServiceTest {
    @Mock private ReadStatusRepository readStatusRepository;
    @Mock private UserRepository userRepository;
    @Mock private ChannelRepository channelRepository;
    @Mock private ReadStatusMapper mapper;
    @InjectMocks private BasicReadStatusService service;
    @Captor private ArgumentCaptor<ReadStatus> captor;

    private final UUID id = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final Instant time = Instant.parse("2026-01-01T00:00:00Z");
    private User user;
    private Channel channel;

    @BeforeEach
    void setUp() {
        user = new User("tester", "tester@test.com", "password", null);
        channel = new Channel(ChannelType.PUBLIC, "general", null);
        ReflectionTestUtils.setField(user, "id", userId);
        ReflectionTestUtils.setField(channel, "id", channelId);
    }

    private ReadStatusDto dto(Instant lastReadAt) {
        return new ReadStatusDto(id, userId, channelId, lastReadAt);
    }

    private void stubParticipants() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
    }

    @Test
    @DisplayName("읽음 상태가 없으면 사용자·채널·시각을 저장한다")
    void createSavesNewReadStatus() {
        stubParticipants();
        when(readStatusRepository.findByUserIdAndChannelId(userId, channelId)).thenReturn(Optional.empty());
        when(readStatusRepository.save(any(ReadStatus.class))).thenAnswer(invocation -> invocation.getArgument(0));
        ReadStatusDto expected = dto(time);
        when(mapper.toDto(any(ReadStatus.class))).thenReturn(expected);

        assertThat(service.create(new ReadStatusCreateRequest(userId, channelId, time))).isSameAs(expected);

        verify(readStatusRepository).save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getChannel()).isSameAs(channel);
        assertThat(captor.getValue().getLastReadAt()).isEqualTo(time);
        verify(mapper).toDto(captor.getValue());
    }

    @Test
    @DisplayName("기존 읽음 상태가 있으면 다시 저장하거나 시각을 덮어쓰지 않는다")
    void createReturnsExistingReadStatus() {
        stubParticipants();
        ReadStatus existing = new ReadStatus(user, channel, time);
        when(readStatusRepository.findByUserIdAndChannelId(userId, channelId)).thenReturn(Optional.of(existing));
        ReadStatusDto expected = dto(time);
        when(mapper.toDto(existing)).thenReturn(expected);

        assertThat(service.create(new ReadStatusCreateRequest(userId, channelId, time.plusSeconds(10))))
                .isSameAs(expected);
        assertThat(existing.getLastReadAt()).isEqualTo(time);
        verify(readStatusRepository, never()).save(any());
    }

    @Test
    @DisplayName("사용자가 없으면 읽음 상태 생성과 채널 조회를 진행하지 않는다")
    void createRejectsMissingUser() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new ReadStatusCreateRequest(userId, channelId, time)))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(channelRepository, readStatusRepository, mapper);
    }

    @Test
    @DisplayName("채널이 없으면 읽음 상태를 저장하지 않는다")
    void createRejectsMissingChannel() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(channelRepository.findById(channelId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new ReadStatusCreateRequest(userId, channelId, time)))
                .isInstanceOf(ChannelNotFoundException.class);
        verifyNoInteractions(readStatusRepository, mapper);
    }

    @Test
    @DisplayName("읽음 상태를 조회하면 매핑된 DTO를 반환한다")
    void findReturnsMappedStatus() {
        ReadStatus status = new ReadStatus(user, channel, time);
        ReadStatusDto expected = dto(time);
        when(readStatusRepository.findById(id)).thenReturn(Optional.of(status));
        when(mapper.toDto(status)).thenReturn(expected);
        assertThat(service.find(id)).isSameAs(expected);
    }

    @Test
    @DisplayName("없는 읽음 상태 조회는 예외를 반환한다")
    void findRejectsMissingStatus() {
        when(readStatusRepository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.find(id)).isInstanceOf(ReadStatusNotFoundException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("사용자별 목록 조회는 각 읽음 상태를 DTO로 변환한다")
    void findAllByUserIdMapsStatuses() {
        ReadStatus status = new ReadStatus(user, channel, time);
        ReadStatusDto expected = dto(time);
        when(readStatusRepository.findAllByUserId(userId)).thenReturn(List.of(status));
        when(mapper.toDto(status)).thenReturn(expected);
        assertThat(service.findAllByUserId(userId)).containsExactly(expected);
    }

    @Test
    @DisplayName("사용자의 읽음 상태가 없으면 빈 목록을 반환한다")
    void findAllByUserIdReturnsEmptyList() {
        when(readStatusRepository.findAllByUserId(userId)).thenReturn(List.of());
        assertThat(service.findAllByUserId(userId)).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("수정 시 마지막 읽음 시각을 변경한다")
    void updateChangesLastReadAt() {
        ReadStatus status = new ReadStatus(user, channel, time);
        Instant updated = time.plusSeconds(10);
        ReadStatusDto expected = dto(updated);
        when(readStatusRepository.findById(id)).thenReturn(Optional.of(status));
        when(mapper.toDto(status)).thenReturn(expected);
        assertThat(service.update(id, new ReadStatusUpdateRequest(updated))).isSameAs(expected);
        assertThat(status.getLastReadAt()).isEqualTo(updated);
    }

    @Test
    @DisplayName("없는 읽음 상태는 수정하지 않는다")
    void updateRejectsMissingStatus() {
        when(readStatusRepository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new ReadStatusUpdateRequest(time)))
                .isInstanceOf(ReadStatusNotFoundException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("존재하는 읽음 상태는 ID로 삭제한다")
    void deleteRemovesExistingStatus() {
        when(readStatusRepository.existsById(id)).thenReturn(true);
        service.delete(id);
        verify(readStatusRepository).deleteById(id);
    }

    @Test
    @DisplayName("없는 읽음 상태 삭제는 예외를 반환하고 삭제를 호출하지 않는다")
    void deleteRejectsMissingStatus() {
        when(readStatusRepository.existsById(id)).thenReturn(false);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(ReadStatusNotFoundException.class);
        verify(readStatusRepository, never()).deleteById(any());
    }
}
