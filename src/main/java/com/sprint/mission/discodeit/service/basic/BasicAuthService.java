package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.auth.LoginRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.AuthService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
public class BasicAuthService implements AuthService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public UserDto login(LoginRequest dto) {
        User user = userRepository.findByUsername(dto.getUsername())
                .orElseThrow(() -> {
                    log.warn("로그인 실패 - 존재하지 않는 사용자");
                    return new BusinessLogicException(ExceptionCode.USER_NOT_FOUND, dto.getUsername());
                });

        if (!user.getPassword().equals(dto.getPassword())) {
            log.warn("로그인 실패 - 비밀번호 불일치, userId={}", user.getId());
            throw new BusinessLogicException(ExceptionCode.INVALID_PASSWORD);
        }

        UserStatus userStatus = user.getStatus();

        if (userStatus == null) {
            log.error("로그인 실패 - 사용자 상태 정보 미존재, userId={}", user.getId());
            throw new BusinessLogicException(ExceptionCode.USER_STATUS_NOT_FOUND);
        }

        userStatus.updateLastActiveAt();

        UserDto userDto = userMapper.userToUserDto(user);

        log.info("로그인 인증 성공 - userId={}", user.getId());

        return userDto;
    }
}
