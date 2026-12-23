package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
  @DisplayName("사용자 생성 성공")
  void create_success() {
    // given
    UserCreateRequest request = new UserCreateRequest("jiseop", "jiseop@test.com", "password");
    UserDto expected = new UserDto(UUID.randomUUID(), "jiseop", "jiseop@test.com", null, true);
    given(userRepository.existsByEmail("jiseop@test.com")).willReturn(false);
    given(userRepository.existsByUsername("jiseop")).willReturn(false);
    given(userMapper.toDto(any(User.class))).willReturn(expected);

    // when
    UserDto result = userService.create(request, Optional.empty());

    // then
    assertThat(result).isEqualTo(expected);
    then(userRepository).should().save(any(User.class));
  }

  @Test
  @DisplayName("사용자 생성 성공 - 프로필 이미지가 있으면 파일도 저장한다")
  void create_success_withProfile() {
    // given
    UserCreateRequest request = new UserCreateRequest("jiseop", "jiseop@test.com", "password");
    byte[] bytes = "image".getBytes();
    BinaryContentCreateRequest profile =
        new BinaryContentCreateRequest("profile.png", "image/png", bytes);

    // when
    userService.create(request, Optional.of(profile));

    // then
    then(binaryContentRepository).should().save(any(BinaryContent.class));
    then(binaryContentStorage).should().put(any(), any());
    then(userRepository).should().save(any(User.class));
  }

  @Test
  @DisplayName("사용자 생성 실패 - 이미 사용 중인 이메일")
  void create_fail_duplicateEmail() {
    // given
    UserCreateRequest request = new UserCreateRequest("jiseop", "jiseop@test.com", "password");
    given(userRepository.existsByEmail("jiseop@test.com")).willReturn(true);

    // when & then
    assertThatThrownBy(() -> userService.create(request, Optional.empty()))
        .isInstanceOf(UserAlreadyExistsException.class);
    then(userRepository).should(never()).save(any(User.class));
  }

  @Test
  @DisplayName("사용자 수정 성공")
  void update_success() {
    // given
    UUID userId = UUID.randomUUID();
    User user = new User("old", "old@test.com", "password", null);
    UserUpdateRequest request = new UserUpdateRequest("new", "new@test.com", "newPassword");
    UserDto expected = new UserDto(userId, "new", "new@test.com", null, true);
    given(userRepository.findById(userId)).willReturn(Optional.of(user));
    given(userRepository.existsByEmail("new@test.com")).willReturn(false);
    given(userRepository.existsByUsername("new")).willReturn(false);
    given(userMapper.toDto(user)).willReturn(expected);

    // when
    UserDto result = userService.update(userId, request, Optional.empty());

    // then
    assertThat(result).isEqualTo(expected);
    assertThat(user.getUsername()).isEqualTo("new");
    assertThat(user.getEmail()).isEqualTo("new@test.com");
  }

  @Test
  @DisplayName("사용자 수정 실패 - 존재하지 않는 사용자")
  void update_fail_userNotFound() {
    // given
    UUID userId = UUID.randomUUID();
    UserUpdateRequest request = new UserUpdateRequest("new", "new@test.com", "newPassword");
    given(userRepository.findById(userId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> userService.update(userId, request, Optional.empty()))
        .isInstanceOf(UserNotFoundException.class);
  }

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
  @DisplayName("사용자 삭제 실패 - 존재하지 않는 사용자")
  void delete_fail_userNotFound() {
    // given
    UUID userId = UUID.randomUUID();
    given(userRepository.existsById(userId)).willReturn(false);

    // when & then
    assertThatThrownBy(() -> userService.delete(userId))
        .isInstanceOf(UserNotFoundException.class);
    then(userRepository).should(never()).deleteById(userId);
  }
}
