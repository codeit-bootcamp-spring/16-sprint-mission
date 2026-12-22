package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.auth.LoginRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exceptions.AuthenticationFailedException;
import com.sprint.mission.discodeit.exceptions.AuthenticationUserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.AuthService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicAuthService implements AuthService {

    // 로그인에 필요한 유저 정보를 조회하기 위해 UserRepository를 주입받는다.
    private final UserRepository userRepository;

    // 사용자가 입력한 비밀번호와 암호화된 비밀번호를 비교한다.
    private final PasswordEncoder passwordEncoder;

    // 사용자 정보를 DTO로 변환하기 위해 Mapper를 주입받는다.
    private final UserMapper userMapper;

    // 로그인에 필요한 사용자 정보 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public UserDto login(LoginRequest request) {

        // 전달받은 username과 일치하는 유저를 조회한다.
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() ->
                        new AuthenticationUserNotFoundException(
                                "아이디 또는 비밀번호가 일치하지 않습니다."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new AuthenticationFailedException(
                    "아이디 또는 비밀번호가 일치하지 않습니다."
            );
        }

        // 로그인에 성공한 유저 정보를 Mapper를 통해 DTO로 변환하여 반환한다.
        // 비밀번호는 외부에 노출하지 않도록 DTO에 포함하지 않는다.
        return userMapper.toDto(user);
    }
}