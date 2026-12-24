package com.sprint.mission.discodeit.service.basic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicUserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserStatusRepository userStatusRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private BinaryContentRepository binaryContentRepository;
    @Mock
    private BinaryContentStorage binaryContentStorage;
    @InjectMocks
    private BasicUserService userService;

    @Test
    @DisplayName("이메일과 사용자 이름이 중복되지 않으면 사용자를 생성한다.")
    void createUser() {
        // given
        UserCreateRequest request =
                new UserCreateRequest("tester", "tester@test.com", "password");

        UserDto user =
                new UserDto(UUID.randomUUID(), request.username(), request.email(), null, false);

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(userRepository.existsByUsername(request.username())).thenReturn(false);
        when(userMapper.toDto(any(User.class))).thenReturn(user);

        // when
        UserDto result = userService.create(request, Optional.empty());

        // then
            // svae()에 전달된 User를 가져올 캡처 도구 생성
        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            // verify : save()가 호출 됐는지 확인 // 그때 User를 capture해둠
        verify(userRepository).save(userCaptor.capture());

            // 잡아둔 user를  꺼내서 검증
        User savedUser = userCaptor.getValue();
        assertEquals(request.username(), savedUser.getUsername());
        assertEquals(request.email(), savedUser.getEmail());
            // 잡아둔 user로 매퍼를 호출했는지 확인
        verify(userMapper).toDto(savedUser);
            // 매퍼에서 받은 유저를 그대로 반환하는지 검증
        assertSame(user, result);
    }

    @Test
    @DisplayName("이메일이 중복 시 예외를 던지고 사용자를 저장하지 않는다.")
    void createUserWithDuplicateEmail() {
        // given
        UserCreateRequest request =
                new UserCreateRequest("tester", "tester@test.com",  "password");

        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        // when then
        assertThrows(UserAlreadyExistsException.class,
                () -> userService.create(request, Optional.empty()));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("사용자의 이름을 변경하고 이메일은 유지한다")
    void updateUser() {
        // given
        User user = new User("tester", "tester@test.com", "password", null);
        UUID userId = UUID.randomUUID();
        UserUpdateRequest request = new UserUpdateRequest("new-tester", null, null);
        UserDto userDto = new UserDto(userId, request.newUsername(), user.getEmail(), null, false);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByUsername(request.newUsername())).thenReturn(false);
        when(userMapper.toDto(user)).thenReturn(userDto);

        // when
        UserDto result = userService.update(userId, request, Optional.empty());

        // then
        assertEquals("new-tester", user.getUsername());
        assertEquals("tester@test.com", user.getEmail());
        verify(userMapper).toDto(user);
        assertSame(userDto, result);
    }

    @Test
    @DisplayName("존재하지 않는 사용자를 수정하면 예외가 발생한다.")
    void updateMissingUser() {
        // given
        UUID userId = UUID.randomUUID();
        UserUpdateRequest request = new UserUpdateRequest("new-tester", null, null);

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        // when then
        assertThrows(UserNotFoundException.class,
                () -> userService.update(userId, request, Optional.empty()));
    }

    @Test
    @DisplayName("존재하는 사용자는 삭제한다")
    void deleteExistingUser() {
        // given
        UUID userId = UUID.randomUUID();
        when(userRepository.existsById(userId)).thenReturn(true);

        // when
        userService.delete(userId);

        // then
        verify(userRepository).deleteById(userId);
    }

    @Test
    @DisplayName("존재하지 않는 사용자라면 예외를 던지고 삭제를 요청하지 않는다")
    void deleteMissingUser() {
        // given
        UUID userId = UUID.randomUUID();
        when(userRepository.existsById(userId)).thenReturn(false);

        // when then
        assertThrows(UserNotFoundException.class, () -> userService.delete(userId));
        verify(userRepository, never()).deleteById(userId);
    }
}