package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.sprint.mission.discodeit.dto.data.UserStatusDto;
import com.sprint.mission.discodeit.dto.request.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusAlreadyExistsException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusNotFoundException;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicUserStatusServiceTest {
    @Mock private UserStatusRepository repository;
    @Mock private UserRepository userRepository;
    @Mock private UserStatusMapper mapper;
    @InjectMocks private BasicUserStatusService service;
    @Captor private ArgumentCaptor<UserStatus> captor;
    private final UUID id = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final Instant time = Instant.parse("2026-01-01T00:00:00Z");

    private User user() {
        return new User("tester", "tester@test.com", "password", null);
    }

    private UserStatusDto dto(Instant lastActiveAt) {
        return new UserStatusDto(id, userId, lastActiveAt);
    }

    @Test
    @DisplayName("사용자 상태를 생성하면 마지막 활동 시각과 양방향 관계를 설정한다")
    void createSavesStatusAndLinksUser() {
        User user = user();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        UserStatusDto expected = dto(time);
        when(mapper.toDto(any(UserStatus.class))).thenReturn(expected);

        assertThat(service.create(new UserStatusCreateRequest(userId, time))).isSameAs(expected);
        verify(repository).save(captor.capture());
        UserStatus saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getLastActiveAt()).isEqualTo(time);
        assertThat(user.getStatus()).isSameAs(saved);
        verify(mapper).toDto(saved);
    }

    @Test
    @DisplayName("이미 상태가 있는 사용자는 중복 생성하지 않는다")
    void createRejectsDuplicateStatus() {
        User user = user();
        new UserStatus(user, time);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        assertThatThrownBy(() -> service.create(new UserStatusCreateRequest(userId, time)))
                .isInstanceOf(UserStatusAlreadyExistsException.class);
        verifyNoInteractions(repository, mapper);
    }

    @Test
    @DisplayName("사용자가 없으면 상태를 생성하지 않는다")
    void createRejectsMissingUser() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new UserStatusCreateRequest(userId, time)))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(repository, mapper);
    }

    @Test
    @DisplayName("사용자 상태 조회는 매핑한 DTO를 반환한다")
    void findReturnsMappedStatus() {
        UserStatus status = new UserStatus(user(), time);
        UserStatusDto expected = dto(time);
        when(repository.findById(id)).thenReturn(Optional.of(status));
        when(mapper.toDto(status)).thenReturn(expected);
        assertThat(service.find(id)).isSameAs(expected);
    }

    @Test
    @DisplayName("없는 사용자 상태 조회는 예외를 반환한다")
    void findRejectsMissingStatus() {
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.find(id)).isInstanceOf(UserStatusNotFoundException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("전체 사용자 상태 목록은 DTO로 변환한다")
    void findAllMapsStatuses() {
        UserStatus status = new UserStatus(user(), time);
        UserStatusDto expected = dto(time);
        when(repository.findAll()).thenReturn(List.of(status));
        when(mapper.toDto(status)).thenReturn(expected);
        assertThat(service.findAll()).containsExactly(expected);
    }

    @Test
    @DisplayName("등록된 사용자 상태가 없으면 빈 목록을 반환한다")
    void findAllReturnsEmptyList() {
        when(repository.findAll()).thenReturn(List.of());
        assertThat(service.findAll()).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("상태 ID로 마지막 활동 시각을 변경한다")
    void updateChangesLastActiveAt() {
        UserStatus status = new UserStatus(user(), time);
        Instant updated = time.plusSeconds(10);
        UserStatusDto expected = dto(updated);
        when(repository.findById(id)).thenReturn(Optional.of(status));
        when(mapper.toDto(status)).thenReturn(expected);
        assertThat(service.update(id, new UserStatusUpdateRequest(updated))).isSameAs(expected);
        assertThat(status.getLastActiveAt()).isEqualTo(updated);
    }

    @Test
    @DisplayName("없는 상태 ID로 수정하면 예외를 반환한다")
    void updateRejectsMissingStatus() {
        when(repository.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new UserStatusUpdateRequest(time)))
                .isInstanceOf(UserStatusNotFoundException.class);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("사용자 ID로 조회한 상태의 활동 시각을 변경한다")
    void updateByUserIdChangesLastActiveAt() {
        UserStatus status = new UserStatus(user(), time);
        Instant updated = time.plusSeconds(10);
        UserStatusDto expected = dto(updated);
        when(repository.findByUserId(userId)).thenReturn(Optional.of(status));
        when(mapper.toDto(status)).thenReturn(expected);
        assertThat(service.updateByUserId(userId, new UserStatusUpdateRequest(updated))).isSameAs(expected);
        assertThat(status.getLastActiveAt()).isEqualTo(updated);
    }

    @Test
    @DisplayName("사용자 ID로 수정할 상태가 없으면 예외 상세에 사용자 ID를 포함한다")
    void updateByUserIdRejectsMissingStatus() {
        when(repository.findByUserId(userId)).thenReturn(Optional.empty());
        UserStatusNotFoundException failure = catchThrowableOfType(UserStatusNotFoundException.class,
                () -> service.updateByUserId(userId, new UserStatusUpdateRequest(time)));
        assertThat(failure).isNotNull();
        assertThat(failure.getDetails()).containsValue(userId);
        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("존재하는 사용자 상태는 ID로 삭제한다")
    void deleteRemovesExistingStatus() {
        when(repository.existsById(id)).thenReturn(true);
        service.delete(id);
        verify(repository).deleteById(id);
    }

    @Test
    @DisplayName("없는 사용자 상태 삭제는 예외를 반환하고 삭제를 호출하지 않는다")
    void deleteRejectsMissingStatus() {
        when(repository.existsById(id)).thenReturn(false);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(UserStatusNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }
}
