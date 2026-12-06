package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.auth.AuthUserRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@RequiredArgsConstructor
@Service
public class BasicAuthService implements AuthService {
    private final UserRepository userRepository;
    private final UserMapper mapper;

    @Override
    @Transactional
    public UserDto login(AuthUserRequest authRequest) {
        String name = authRequest.username();
        String password = authRequest.password();

        User user = this.userRepository.findByUsername(name).orElseThrow(
                () -> new IllegalArgumentException("로그인에 실패했습니다. 아이디 또는 비밀번호를 확인해주세요."));
        if (!user.getPassword().equals(password)) {
            throw new IllegalArgumentException("로그인에 실패했습니다. 아이디 또는 비밀번호를 확인해주세요.");
        }
        user.getStatus().update(Instant.now());
        return mapper.toDto(user);
    }
}
