package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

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
import java.util.Map;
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

    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("create 성공: 사용자와 사용자 상태를 저장한다")
    void create_success() {
        // given
        UserCreateRequest request = new UserCreateRequest("woody", "woody@test.com", "password");
        UserDto expected = new UserDto(userId, "woody", "woody@test.com", null, true);
        given(userRepository.existsByEmail("woody@test.com")).willReturn(false);
        given(userRepository.existsByUsername("woody")).willReturn(false);
        given(userMapper.toDto(any(User.class))).willReturn(expected);

        // when
        UserDto result = userService.create(request, Optional.empty());

        // then
        assertThat(result).isEqualTo(expected);
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        then(userRepository).should().save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getUsername()).isEqualTo("woody");
        assertThat(saved.getEmail()).isEqualTo("woody@test.com");
        assertThat(saved.getStatus()).isNotNull();
        then(binaryContentStorage).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("create 성공: 프로필 이미지가 있으면 메타데이터와 파일을 함께 저장한다")
    void create_withProfile_success() {
        // given
        byte[] bytes = "image".getBytes();
        UserCreateRequest request = new UserCreateRequest("woody", "woody@test.com", "password");
        BinaryContentCreateRequest profile =
                new BinaryContentCreateRequest("profile.png", "image/png", bytes);

        // when
        userService.create(request, Optional.of(profile));

        // then
        then(binaryContentRepository).should().save(any(BinaryContent.class));
        then(binaryContentStorage).should().put(any(), eq(bytes));
    }

    @Test
    @DisplayName("create 실패: 이메일이 중복되면 예외가 발생한다")
    void create_duplicateEmail_fail() {
        // given
        UserCreateRequest request = new UserCreateRequest("woody", "woody@test.com", "password");
        given(userRepository.existsByEmail("woody@test.com")).willReturn(true);

        // when & then
        assertThatThrownBy(() -> userService.create(request, Optional.empty()))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasFieldOrPropertyWithValue("details", Map.of("email", "woody@test.com"));
        then(userRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("create 실패: 사용자 이름이 중복되면 예외가 발생한다")
    void create_duplicateUsername_fail() {
        // given
        UserCreateRequest request = new UserCreateRequest("woody", "woody@test.com", "password");
        given(userRepository.existsByEmail("woody@test.com")).willReturn(false);
        given(userRepository.existsByUsername("woody")).willReturn(true);

        // when & then
        assertThatThrownBy(() -> userService.create(request, Optional.empty()))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasFieldOrPropertyWithValue("details", Map.of("username", "woody"));
        then(userRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("update 성공: 사용자 정보를 변경한다")
    void update_success() {
        // given
        User user = new User("woody", "woody@test.com", "password", null);
        UserUpdateRequest request = new UserUpdateRequest("buzz", "buzz@test.com", "newPassword");
        UserDto expected = new UserDto(userId, "buzz", "buzz@test.com", null, true);
        given(userRepository.findById(userId)).willReturn(Optional.of(user));
        given(userMapper.toDto(user)).willReturn(expected);

        // when
        UserDto result = userService.update(userId, request, Optional.empty());

        // then
        assertThat(result).isEqualTo(expected);
        assertThat(user.getUsername()).isEqualTo("buzz");
        assertThat(user.getEmail()).isEqualTo("buzz@test.com");
        assertThat(user.getPassword()).isEqualTo("newPassword");
    }

    @Test
    @DisplayName("update 실패: 존재하지 않는 사용자면 예외가 발생한다")
    void update_userNotFound_fail() {
        // given
        UserUpdateRequest request = new UserUpdateRequest("buzz", null, null);
        given(userRepository.findById(userId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userService.update(userId, request, Optional.empty()))
                .isInstanceOf(UserNotFoundException.class)
                .hasFieldOrPropertyWithValue("details", Map.of("userId", userId));
    }

    @Test
    @DisplayName("delete 성공: 존재하는 사용자를 삭제한다")
    void delete_success() {
        // given
        given(userRepository.existsById(userId)).willReturn(true);

        // when
        userService.delete(userId);

        // then
        then(userRepository).should().deleteById(userId);
    }

    @Test
    @DisplayName("delete 실패: 존재하지 않는 사용자면 예외가 발생한다")
    void delete_userNotFound_fail() {
        // given
        given(userRepository.existsById(userId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> userService.delete(userId))
                .isInstanceOf(UserNotFoundException.class);
        then(userRepository).should(never()).deleteById(any());
    }
}