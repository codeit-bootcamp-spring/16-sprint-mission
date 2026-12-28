package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BasicUserServiceTest {

    @Mock
    UserRepository userRepository;
    @Mock
    UserStatusRepository userStatusRepository;
    @Mock
    UserMapper userMapper;
    @Mock
    BinaryContentRepository binaryContentRepository;
    @Mock
    BinaryContentStorage binaryContentStorage;

    @InjectMocks
    BasicUserService userService;


    @Test
    @DisplayName("사용자 생성 성공 테스트")
    void createUserSuccess() {
        // given
        UserCreateRequest request =
                new UserCreateRequest("tester", "test@test.com", "password123");
        UserDto expected =
                new UserDto(UUID.randomUUID(), "tester", "test@test.com", null, true);

        when(userRepository.existsByEmail("test@test.com")).thenReturn(false);
        when(userRepository.existsByUsername("tester")).thenReturn(false);
        when(userMapper.toDto(any(User.class))).thenReturn(expected);

        // when
        UserDto result = userService.create(request, Optional.empty());

        // then
        assertThat(result).isEqualTo(expected);
        verify(userRepository).save(any(User.class));
        verifyNoInteractions(binaryContentStorage);
    }

    @Test
    @DisplayName("사용자 생성 성공 테스트 - 프로필 이미지 저장")
    void createUserSuccessWithProfile() {
        // given
        UserCreateRequest request =
                new UserCreateRequest("tester", "test@test.com", "password123");
        byte[] bytes = "image".getBytes();
        BinaryContentCreateRequest profileRequest =
                new BinaryContentCreateRequest("profile.png", "image/png", bytes);
        UserDto expected =
                new UserDto(UUID.randomUUID(), "tester", "test@test.com", null, true);

        when(userRepository.existsByEmail("test@test.com")).thenReturn(false);
        when(userRepository.existsByUsername("tester")).thenReturn(false);
        when(userMapper.toDto(any(User.class))).thenReturn(expected);

        // when
        UserDto result = userService.create(request, Optional.of(profileRequest));

        // then
        assertThat(result).isEqualTo(expected);
        verify(binaryContentRepository).save(any(BinaryContent.class));
        verify(binaryContentStorage).put(any(), eq(bytes));

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getProfile().getFileName()).isEqualTo("profile.png");
    }

    @Test
    @DisplayName("사용자 생성 실패 테스트 - 이메일 중복")
    void createUserFailByEmail() {
        // given
        UserCreateRequest request =
                new UserCreateRequest("tester", "test@test.com", "password123");
        when(userRepository.existsByEmail("test@test.com")).thenReturn(true);

        // when, then
        assertThrows(UserAlreadyExistsException.class,
                () -> userService.create(request, Optional.empty()));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("사용자 생성 실패 테스트 - 이름 중복")
    void createUserFailByUsername() {
        // given
        UserCreateRequest request =
                new UserCreateRequest("tester", "test@test.com", "password123");
        when(userRepository.existsByEmail("test@test.com")).thenReturn(false);
        when(userRepository.existsByUsername("tester")).thenReturn(true);

        // when, then
        assertThrows(UserAlreadyExistsException.class,
                () -> userService.create(request, Optional.empty()));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("사용자 수정 성공 테스트")
    void updateUserSuccess() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User("tester", "test@test.com", "password123", null);
        UserUpdateRequest request =
                new UserUpdateRequest("updateTester", "updateTester@test.com", "password1234");
        UserDto expected =
                new UserDto(userId, "updateTester", "updateTester@test.com", null, true);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("updateTester@test.com")).thenReturn(false);
        when(userRepository.existsByUsername("updateTester")).thenReturn(false);
        when(userMapper.toDto(user)).thenReturn(expected);

        // when
        UserDto result = userService.update(userId, request, Optional.empty());

        // then
        assertThat(result).isEqualTo(expected);
        assertThat(user.getUsername()).isEqualTo("updateTester");
        assertThat(user.getEmail()).isEqualTo("updateTester@test.com");
    }

    @Test
    @DisplayName("사용자 수정 성공 테스트 - 프로필 이미지 변경")
    void updateUserSuccessWithProfile() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User("tester", "test@test.com", "password123", null);
        UserUpdateRequest request =
                new UserUpdateRequest("updateTester", "updateTester@test.com", "password1234");
        byte[] bytes = "new image".getBytes();
        BinaryContentCreateRequest profileRequest =
                new BinaryContentCreateRequest("new-profile.png", "image/png", bytes);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("updateTester@test.com")).thenReturn(false);
        when(userRepository.existsByUsername("updateTester")).thenReturn(false);

        // when
        userService.update(userId, request, Optional.of(profileRequest));

        // then
        verify(binaryContentRepository).save(any(BinaryContent.class));
        verify(binaryContentStorage).put(any(), eq(bytes));
        assertThat(user.getProfile().getFileName()).isEqualTo("new-profile.png");
    }

    @Test
    @DisplayName("사용자 수정 실패 테스트 - 이메일 중복")
    void updateUserFailByEmail() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User("tester", "test@test.com", "password123", null);
        UserUpdateRequest request =
                new UserUpdateRequest("updateTester", "usedTest@test.com", "password1234");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("usedTest@test.com")).thenReturn(true);
        // when, then
        assertThrows(UserAlreadyExistsException.class,
                () -> userService.update(userId, request, Optional.empty()));

        assertThat(user.getUsername()).isEqualTo("tester");
        assertThat(user.getEmail()).isEqualTo("test@test.com");
    }

    @Test
    @DisplayName("사용자 수정 실패 테스트 - 사용자 이름 중복")
    void updateUserFailByUsername() {
        // given
        UUID userId = UUID.randomUUID();
        User user = new User("tester", "test@test.com", "password123", null);
        UserUpdateRequest request =
                new UserUpdateRequest("usedTester", "updateTest@test.com", "password1234");

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("updateTest@test.com")).thenReturn(false);
        when(userRepository.existsByUsername("usedTester")).thenReturn(true);
        // when. then
        assertThrows(UserAlreadyExistsException.class,
                () -> userService.update(userId, request, Optional.empty()));
        assertThat(user.getUsername()).isEqualTo("tester");
        assertThat(user.getEmail()).isEqualTo("test@test.com");
    }

    @Test
    @DisplayName("사용자 삭제 성공 테스트")
    void deleteUserSuccess() {
        // given
        UUID userId = UUID.randomUUID();
        when(userRepository.existsById(userId)).thenReturn(true);
        // when
        userService.delete(userId);
        // then
        verify(userRepository).deleteById(userId);
    }

    @Test
    @DisplayName("사용자 삭제 실패 테스트 - 해당 사용자가 없음")
    void deleteUserFailByNotExist() {
        // given
        UUID userId = UUID.randomUUID();

        when(userRepository.existsById(userId)).thenReturn(false);
        // when, then
        assertThrows(UserNotFoundException.class,
                () -> userService.delete(userId));
    }

}