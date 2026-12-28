package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.exception.userstatus.DuplicateUserStatusException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusNotFoundException;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.fixture.UserStatusFixture;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.mapper.UserStatusMapperImpl;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.basic.BasicUserStatusService;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class UserStatusServiceTest {
    @Mock
    private UserStatusRepository userStatusRepository;

    @Mock
    private UserRepository userRepository;

    @Spy
    private UserStatusMapper mapper = new UserStatusMapperImpl();

    @InjectMocks
    private BasicUserStatusService userStatusService;

    // ===== 생성 =====

    @Test
    @DisplayName("사용자 상태가 정상적으로 생성된다")
    void create_success() {
        // given
        UUID userId = UUID.randomUUID();
        Instant lastActiveTime = Instant.now();
        UserStatusCreateRequest request = new UserStatusCreateRequest(userId, lastActiveTime);
        User user = UserFixture.builder().id(UUID.randomUUID()).build();
        UserStatus userStatus = UserStatusFixture.builder().id(UUID.randomUUID()).user(user).build();
        ArgumentCaptor<UserStatus> captor = ArgumentCaptor.forClass(UserStatus.class);

        given(userRepository.findById(userId)).willReturn(Optional.of(user));
        given(userStatusRepository.existsByUserId(userId)).willReturn(false);
        given(userStatusRepository.save(any(UserStatus.class))).willReturn(userStatus);

        // when
        UserStatusDto result = userStatusService.create(request);

        // then
        then(userStatusRepository).should().save(captor.capture());
        assertThat(captor.getValue().getUser()).isSameAs(user);
        assertThat(captor.getValue().getLastActiveAt()).isEqualTo(lastActiveTime);
        assertThat(result.id()).isEqualTo(userStatus.getId());
        assertThat(result.userId()).isEqualTo(user.getId());
    }

    @Test
    @DisplayName("이미 상태 정보가 존재하면 생성에 실패한다")
    void create_fail_duplicate() {
        // given
        UUID userId = UUID.randomUUID();
        UserStatusCreateRequest request = new UserStatusCreateRequest(userId, Instant.now());

        given(userRepository.findById(userId))
                .willReturn(Optional.of(UserFixture.defaultUser()));
        given(userStatusRepository.existsByUserId(userId)).willReturn(true);

        // when & then
        assertThatThrownBy(() -> userStatusService.create(request))
                .isInstanceOf(DuplicateUserStatusException.class);

        then(userStatusRepository).should(never()).save(any(UserStatus.class));
    }

    @Test
    @DisplayName("존재하지 않는 사용자이면 생성에 실패한다")
    void create_fail_userNotFound() {
        // given
        UUID userId = UUID.randomUUID();
        UserStatusCreateRequest request = new UserStatusCreateRequest(userId, Instant.now());

        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userStatusService.create(request))
                .isInstanceOf(UserNotFoundException.class);

        then(userStatusRepository).shouldHaveNoInteractions();
    }

    // ===== 수정 =====

    @Test
    @DisplayName("마지막 활동 시간이 정상적으로 수정된다")
    void update_success() {
        // given
        UUID id = UUID.randomUUID();
        UserStatus userStatus = UserStatusFixture.builder().id(UUID.randomUUID()).build();
        Instant newLastActiveAt = Instant.now().plusSeconds(60);
        UserStatusUpdateRequest request = new UserStatusUpdateRequest(newLastActiveAt);

        given(userStatusRepository.findById(id)).willReturn(Optional.of(userStatus));

        // when
        UserStatusDto result = userStatusService.update(id, request);

        // then
        assertThat(userStatus.getLastActiveAt()).isEqualTo(newLastActiveAt);
        assertThat(result.lastActiveAt()).isEqualTo(newLastActiveAt);
    }

    @Test
    @DisplayName("존재하지 않는 상태 정보는 수정할 수 없다")
    void update_fail_notFound() {
        // given
        UUID id = UUID.randomUUID();
        UserStatusUpdateRequest request = new UserStatusUpdateRequest(Instant.now());

        given(userStatusRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userStatusService.update(id, request))
                .isInstanceOf(UserStatusNotFoundException.class);
    }

    @Test
    @DisplayName("사용자 ID로 마지막 활동 시간이 정상적으로 수정된다")
    void updateByUserId_success() {
        // given
        User user = UserFixture.builder().id(UUID.randomUUID()).build();
        UUID userId = user.getId();
        UserStatus userStatus = UserStatusFixture.builder().id(UUID.randomUUID()).user(user).build();
        Instant newLastActiveAt = Instant.now().plusSeconds(60);
        UserStatusUpdateRequest request = new UserStatusUpdateRequest(newLastActiveAt);

        given(userStatusRepository.findByUserId(userId)).willReturn(Optional.of(userStatus));

        // when
        UserStatusDto result = userStatusService.updateByUserId(userId, request);

        // then
        assertThat(result.userId()).isEqualTo(userId);
        assertThat(result.lastActiveAt()).isEqualTo(newLastActiveAt);
    }

    @Test
    @DisplayName("상태 정보가 없는 사용자 ID로는 수정할 수 없다")
    void updateByUserId_fail_notFound() {
        // given
        UUID userId = UUID.randomUUID();
        UserStatusUpdateRequest request = new UserStatusUpdateRequest(Instant.now());

        given(userStatusRepository.findByUserId(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userStatusService.updateByUserId(userId, request))
                .isInstanceOf(UserStatusNotFoundException.class);
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("사용자 상태가 정상적으로 삭제된다")
    void delete_success() {
        // given
        UUID id = UUID.randomUUID();
        UserStatus userStatus = UserStatusFixture.builder().id(UUID.randomUUID()).build();

        given(userStatusRepository.findById(id)).willReturn(Optional.of(userStatus));

        // when
        userStatusService.delete(id);

        // then
        then(userStatusRepository).should().delete(userStatus);
    }

    @Test
    @DisplayName("존재하지 않는 상태 정보는 삭제할 수 없다")
    void delete_fail_notFound() {
        // given
        UUID id = UUID.randomUUID();

        given(userStatusRepository.findById(id)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userStatusService.delete(id))
                .isInstanceOf(UserStatusNotFoundException.class);

        then(userStatusRepository).should(never()).delete(any(UserStatus.class));
    }
}
