package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.user.InvalidPasswordException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;


@Slf4j
@Service
@RequiredArgsConstructor
public class BasicAuthService implements AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional(readOnly = true)
    public UserDto.Response login(UserDto.LoginRequest request) {
        log.debug("로그인 시작");
        // 아이디 칸에 비밀번호를 잘못 입력할 수 있어 입력값은 로그와 details에 남기지 않음
        User loginUser = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new UserNotFoundException(Map.of()));
        if (!loginUser.getPassword().equals(request.getPassword())) {
            throw new InvalidPasswordException(Map.of());
        }
        log.info("로그인 완료: userId={}", loginUser.getId());
        return userMapper.toDto(loginUser);
    }
}
