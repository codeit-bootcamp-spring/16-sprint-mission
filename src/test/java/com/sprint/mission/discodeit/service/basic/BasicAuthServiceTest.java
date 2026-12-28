package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.LoginRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.auth.InvalidCredentialsException;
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
    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @InjectMocks private BasicAuthService service;

    @Test
    @DisplayName("이름과 비밀번호가 일치하면 사용자 DTO를 반환한다")
    void loginReturnsUserWhenCredentialsMatch() {
        User user = new User("tester", "tester@test.com", "password", null);
        UserDto expected = new UserDto(UUID.randomUUID(), "tester", "tester@test.com", null, true);
        when(userRepository.findByUsername("tester")).thenReturn(Optional.of(user));
        when(userMapper.toDto(user)).thenReturn(expected);

        assertThat(service.login(new LoginRequest("tester", "password"))).isSameAs(expected);
        verify(userMapper).toDto(user);
    }

    @Test
    @DisplayName("없는 사용자로 로그인하면 사용자 미존재 예외를 반환한다")
    void loginRejectsMissingUser() {
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("missing", "password")))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(userMapper);
    }

    @Test
    @DisplayName("비밀번호가 다르면 인증 실패 예외를 반환하고 DTO를 만들지 않는다")
    void loginRejectsWrongPassword() {
        User user = new User("tester", "tester@test.com", "password", null);
        when(userRepository.findByUsername("tester")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new LoginRequest("tester", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);
        verifyNoInteractions(userMapper);
    }
}
