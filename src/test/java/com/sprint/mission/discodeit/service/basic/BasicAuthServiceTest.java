package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.LoginRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.InvalidCredentialsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BasicAuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private BasicAuthService authService;

    private final User user = new User("woody", "woody@test.com", "password", null);

    @Test
    @DisplayName("login 성공: 이름과 비밀번호가 일치하면 사용자를 반환한다")
    void login_success() {
        // given
        UserDto expected = new UserDto(UUID.randomUUID(), "woody", "woody@test.com", null, true);
        given(userRepository.findByUsername("woody")).willReturn(Optional.of(user));
        given(userMapper.toDto(user)).willReturn(expected);

        // when & then
        assertThat(authService.login(new LoginRequest("woody", "password"))).isEqualTo(expected);
    }

    @Test
    @DisplayName("login 실패: 존재하지 않는 사용자면 예외가 발생한다")
    void login_userNotFound_fail() {
        // given
        given(userRepository.findByUsername("woody")).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> authService.login(new LoginRequest("woody", "password")))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("login 실패: 비밀번호가 다르면 예외가 발생한다")
    void login_wrongPassword_fail() {
        // given
        given(userRepository.findByUsername("woody")).willReturn(Optional.of(user));

        // when & then
        assertThatThrownBy(() -> authService.login(new LoginRequest("woody", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}