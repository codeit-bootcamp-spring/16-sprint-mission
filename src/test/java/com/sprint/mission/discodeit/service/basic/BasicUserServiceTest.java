package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class BasicUserServiceTest {

    @Mock UserRepository userRepository;
    @Mock UserMapper userMapper;
    @Mock UserStatusRepository userStatusRepository;
    @Mock BinaryContentRepository binaryContentRepository;
    @Mock BinaryContentStorage binaryContentStorage;

    @InjectMocks BasicUserService userService;

    // create
    @Test
    @DisplayName("사용자 생성 성공")
    void create_success() {
        // given
        UserCreateRequest request = new UserCreateRequest("hong", "hong@test.com", "password123");
        UserDto expected = new UserDto(UUID.randomUUID(), request.username(), request.email(), null, false);

        given(userRepository.existsByEmail(request.email())).willReturn(false);
        given(userRepository.existsByUsername(request.username())).willReturn(false);
        given(userMapper.toDto(any(User.class))).willReturn(expected);

        // when
        UserDto result = userService.create(request, Optional.empty());

        // then
        assertThat(result.username()).isEqualTo("hong");
        then(userRepository).should().save(any(User.class));

    }

    @Test
    @DisplayName("사용자 생성 실패(이메일 중복)")
    void create_fail() {
        // given
        UserCreateRequest request = new UserCreateRequest("kim", "kim@test.com", "password1234");
        given(userRepository.existsByEmail(request.email())).willReturn(true);

        // when & then
        assertThatThrownBy(() -> userService.create(request, Optional.empty()))
                .isInstanceOf(UserAlreadyExistsException.class);
        then(userRepository).should(never()).save(any());

    }

    // update
    @Test
    @DisplayName("사용자 수정 성공")
    void update_success() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User("kim", "kim@test.com", "password1234", null);
        UserUpdateRequest request = new UserUpdateRequest("hong", null, null);
        UserDto expected = new UserDto(userId, request.newUsername(), request.newEmail(), null, false);

        given(userRepository.findById(userId)).willReturn(Optional.of(user));
        given(userMapper.toDto(user)).willReturn(expected);

        // when
        UserDto result = userService.update(userId, request, Optional.empty());

        // then
        assertThat(result.username()).isEqualTo("hong");
        assertThat(user.getUsername()).isEqualTo("hong");
    }

    @Test
    @DisplayName("사용자 수정 실패")
    void update_fail() {
        // given
        UUID userId = UUID.randomUUID();
        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userService.update(userId, new UserUpdateRequest("hong", null, null), Optional.empty()))
                .isInstanceOf(UserNotFoundException.class);

    }

    // delete
    @Test
    @DisplayName("사용자 삭제 성공")
    void delete_success() {
        // given
        UUID userId = UUID.randomUUID();
        given(userRepository.existsById(userId)).willReturn(true);

        // when
        userService.delete(userId);

        // then
        then(userRepository).should().deleteById(userId);

    }

    @Test
    @DisplayName("사용자 삭제 실패")
    void delete_fail() {
        // given
        UUID userId = UUID.randomUUID();
        given(userRepository.existsById(userId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> userService.delete(userId))
                .isInstanceOf(UserNotFoundException.class);
        then(userRepository).should(never()).deleteById(any());
    }
}