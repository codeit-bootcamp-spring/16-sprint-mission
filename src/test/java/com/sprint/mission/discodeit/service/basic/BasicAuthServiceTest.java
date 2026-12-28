package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.InvalidPasswordException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BasicAuthServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final BasicAuthService authService = new BasicAuthService(userRepository, userMapper);
    private final User user = new User();

    @BeforeEach
    void setUp() {
        user.setUsername("a");
        user.setPassword("1111");
        when(userRepository.findByUsername("a")).thenReturn(Optional.of(user));
    }

    @Test
    void 비밀번호가_일치하면_로그인한다() {
        UserDto.Response response = new UserDto.Response(null, "a", null, null, true);
        when(userMapper.toDto(user)).thenReturn(response);

        assertThat(authService.login(request("a", "1111"))).isSameAs(response);
    }

    @Test
    void 없는_유저면_입력값을_노출하지_않고_예외를_던진다() {
        assertThatThrownBy(() -> authService.login(request("none", "1111")))
                .isInstanceOfSatisfying(UserNotFoundException.class,
                        e -> assertThat(e.getDetails()).isEmpty());
    }

    @Test
    void 비밀번호가_다르면_입력값을_노출하지_않고_예외를_던진다() {
        assertThatThrownBy(() -> authService.login(request("a", "2222")))
                .isInstanceOfSatisfying(InvalidPasswordException.class,
                        e -> assertThat(e.getDetails()).isEmpty());
    }

    private UserDto.LoginRequest request(String username, String password) {
        return new UserDto.LoginRequest(username, password);
    }
}
