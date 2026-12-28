
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.sprint.mission.discodeit.exception.InvalidRequestException;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private UserStatusRepository statusRepository;

  @Mock
  private BinaryContentService binaryContentService;

  @Mock
  private UserMapper mapper;

  @Mock
  private UserStatusMapper statusMapper;

  @Mock
  private BCryptPasswordEncoder encoder;

  @InjectMocks
  private UserService service;

  @Test
  void 사용자생성_성공() {
    UserCreateRequest request = new UserCreateRequest(
        "tester",
        "tester@example.com",
        "password123"
    );

    UserDto expected = new UserDto(
        UUID.randomUUID(),
        "tester",
        "tester@example.com",
        null,
        false
    );

    given(encoder.encode("password123"))
        .willReturn("encoded-password");

    given(userRepository.save(any(User.class)))
        .willAnswer(invocation -> invocation.getArgument(0));

    given(mapper.toDto(any(User.class))).willReturn(expected);

    UserDto result = service.create(request, null);

    assertThat(result).isEqualTo(expected);
    verify(userRepository).save(any(User.class));
  }

  @Test
  void 사용자생성_실패_중복이름() {
    UserCreateRequest request = new UserCreateRequest(
        "tester",
        "tester@example.com",
        "password123"
    );

    given(userRepository.existsByUsernameIgnoreCase("tester"))
        .willReturn(true);

    assertThatThrownBy(() -> service.create(request, null))
        .isInstanceOf(UserAlreadyExistException.class);
  }

  @Test
  void 사용자생성_실패_잘못된이메일() {
    UserCreateRequest request = new UserCreateRequest(
        "tester",
        "invalid-email",
        "password123"
    );

    assertThatThrownBy(() -> service.create(request, null))
        .isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void 사용자수정_성공() {
    UUID userId = UUID.randomUUID();

    User user = new User(
        "oldname",
        "old@example.com",
        "encoded-password"
    );

    given(userRepository.findById(userId))
        .willReturn(Optional.of(user));

    service.update(
        userId,
        new UserUpdateRequest("newname", null, null),
        null
    );

    assertThat(user.getUsername()).isEqualTo("newname");
    verify(userRepository).findById(userId);
  }

  @Test
  void 사용자수정_실패_없는사용자() {
    UUID userId = UUID.randomUUID();

    given(userRepository.findById(userId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() ->
        service.update(
            userId,
            new UserUpdateRequest("newname", null, null),
            null
        )
    ).isInstanceOf(UserNotFoundException.class);
  }

  @Test
  void 사용자삭제_성공() {
    UUID userId = UUID.randomUUID();

    User user = new User(
        "tester",
        "tester@example.com",
        "password"
    );

    given(userRepository.findById(userId))
        .willReturn(Optional.of(user));

    service.delete(userId);

    verify(userRepository).delete(user);
    verify(userRepository).flush();
  }

  @Test
  void 사용자삭제_실패_없는사용자() {
    UUID userId = UUID.randomUUID();

    given(userRepository.findById(userId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() -> service.delete(userId))
        .isInstanceOf(UserNotFoundException.class);
  }
}
