package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.auth.AuthUserRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.auth.InvalidCredentialsException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.AuthService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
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

        log.debug("[Auth] 로그인 시도 - username={}", name);

        User user = userRepository.findByUsername(name)
                .orElseThrow(InvalidCredentialsException::new);

        if (!user.getPassword().equals(password)) {
            log.debug("[Auth] 로그인 실패 (비밀번호 불일치) - userId={}, username={}", user.getId(), name);
            throw new InvalidCredentialsException();
        }

        user.getStatus().update(Instant.now());

        log.debug("[Auth] 사용자 접속 상태 갱신 완료 - userId={}, updatedAt={}", user.getId(), user.getStatus().getLastActiveAt());
        log.info("[Auth] 로그인 성공 - userId={}, username={}", user.getId(), name);

        return mapper.toDto(user);
    }
}
