package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.EmailAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.exception.user.UsernameAlreadyExistsException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.DataCleanupService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BasicUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private BinaryContentRepository binaryContentRepository;

    @Mock
    private DataCleanupService dataCleanupService;

    @Mock
    private BinaryContentStorage binaryContentStorage;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private BasicUserService userService;

    private final UUID userId = UUID.randomUUID();

    // ==================== 사용자 생성 ====================

    @Test
    @DisplayName("사용자 생성에 성공한다")
    void createUser_success() throws IOException {
        // given
        UserCreateRequest request = createRequest(
                "testUser", "test@example.com"
        );

        User user = createUser();

        UserDto expected = UserDto.builder()
                .id(userId)
                .username(request.username())
                .email(request.email())
                .online(false)
                .build();

        when(userRepository.existsByUsername(request.username()))
                .thenReturn(false);

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenReturn(user);

        when(userMapper.userToUserDto(user))
                .thenReturn(expected);

        // when
        UserDto result = userService.createUser(request, null);

        // then
        assertEquals(expected, result);

        verify(userRepository).save(any(User.class));
        verify(userMapper).userToUserDto(user);
    }

    @Test
    @DisplayName("이미 존재하는 사용자 이름으로 생성하면 예외가 발생한다")
    void createUser_duplicateUsername() {
        // given
        UserCreateRequest request = createRequest(
                "duplicateUser", "test@example.com"
        );

        when(userRepository.existsByUsername(request.username()))
                .thenReturn(true);

        // when & then
        assertThrows(
                UsernameAlreadyExistsException.class,
                () -> userService.createUser(request, null)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("이미 존재하는 이메일로 생성하면 예외가 발생한다")
    void createUser_duplicateEmail() {
        // given
        UserCreateRequest request = createRequest(
                "testUser", "duplicate@example.com"
        );

        when(userRepository.existsByUsername(request.username()))
                .thenReturn(false);

        when(userRepository.existsByEmail(request.email()))
                .thenReturn(true);

        // when & then
        assertThrows(
                EmailAlreadyExistsException.class,
                () -> userService.createUser(request, null)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    // ==================== 사용자 수정 ====================

    @Test
    @DisplayName("사용자 정보 수정에 성공한다")
    void updateUser_success() throws IOException {
        // given
        User user = createUser();

        UserUpdateRequest request = UserUpdateRequest.builder()
                .newUsername("newUser")
                .newEmail("new@example.com")
                .newPassword("newPassword123")
                .build();

        UserDto expected = UserDto.builder()
                .id(userId)
                .username(request.newUsername())
                .email(request.newEmail())
                .online(false)
                .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByUsernameAndIdNot(
                request.newUsername(), userId))
                .thenReturn(false);

        when(userRepository.existsByEmailAndIdNot(
                request.newEmail(), userId))
                .thenReturn(false);

        when(userMapper.userToUserDto(user))
                .thenReturn(expected);

        // when
        UserDto result = userService.updateUser(
                userId, request, null
        );

        // then
        assertEquals(expected, result);
        assertEquals(request.newUsername(), user.getUsername());
        assertEquals(request.newEmail(), user.getEmail());
        assertEquals(request.newPassword(), user.getPassword());

        verify(userRepository).findById(userId);
        verify(userMapper).userToUserDto(user);
    }

    @Test
    @DisplayName("존재하지 않는 사용자를 수정하면 예외가 발생한다")
    void updateUser_userNotFound() {
        // given
        UserUpdateRequest request = UserUpdateRequest.builder()
                .newUsername("newUser")
                .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                UserNotFoundException.class,
                () -> userService.updateUser(userId, request, null)
        );
    }

    @Test
    @DisplayName("이미 존재하는 사용자 이름으로 수정하면 예외가 발생한다")
    void updateUser_duplicateUsername() {
        // given
        User user = createUser();

        UserUpdateRequest request = UserUpdateRequest.builder()
                .newUsername("duplicateUser")
                .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByUsernameAndIdNot(
                request.newUsername(), userId))
                .thenReturn(true);

        // when & then
        assertThrows(
                UsernameAlreadyExistsException.class,
                () -> userService.updateUser(userId, request, null)
        );

        assertEquals("testUser", user.getUsername());
    }

    @Test
    @DisplayName("이미 존재하는 이메일로 수정하면 예외가 발생한다")
    void updateUser_duplicateEmail() {
        // given
        User user = createUser();

        UserUpdateRequest request = UserUpdateRequest.builder()
                .newEmail("duplicate@example.com")
                .build();

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(userRepository.existsByEmailAndIdNot(
                request.newEmail(), userId))
                .thenReturn(true);

        // when & then
        assertThrows(
                EmailAlreadyExistsException.class,
                () -> userService.updateUser(userId, request, null)
        );

        assertEquals("test@example.com", user.getEmail());
    }

    // ==================== 사용자 삭제 ====================

    @Test
    @DisplayName("사용자 삭제에 성공한다")
    void deleteUser_success() {
        // when
        userService.deleteUser(userId);

        // then
        verify(dataCleanupService).deleteUserData(userId);
    }

    @Test
    @DisplayName("존재하지 않는 사용자를 삭제하면 예외가 발생한다")
    void deleteUser_userNotFound() {
        // given
        doThrow(new UserNotFoundException(userId))
                .when(dataCleanupService)
                .deleteUserData(userId);

        // when & then
        assertThrows(
                UserNotFoundException.class,
                () -> userService.deleteUser(userId)
        );

        verify(dataCleanupService).deleteUserData(userId);
    }

    // ==================== 공통 테스트 데이터 ====================

    private UserCreateRequest createRequest(
            String username,
            String email
    ) {
        return UserCreateRequest.builder()
                .username(username)
                .email(email)
                .password("password123")
                .build();
    }

    private User createUser() {
        return new User(
                "testUser",
                "password123",
                "test@example.com"
        );
    }
}
