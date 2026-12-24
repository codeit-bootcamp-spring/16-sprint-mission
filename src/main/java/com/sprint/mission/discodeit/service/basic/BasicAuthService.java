package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.auth.AuthenticationFailedException;
import com.sprint.mission.discodeit.exception.auth.AuthenticationUserNotFoundException;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.auth.LoginRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.AuthService;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BasicAuthService implements AuthService {

    // 로그인에 필요한 유저 정보를 조회하기 위해 UserRepository를 주입받는다.
    private final UserRepository userRepository;

    // 입력한 비밀번호가 저장된 BCrypt 해시와 일치하는지 검증한다.
    private final PasswordEncoder passwordEncoder;

    // 사용자 정보를 DTO로 변환하기 위해 Mapper를 주입받는다.
    private final UserMapper userMapper;

    // 로그인에 필요한 사용자 정보 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public UserDto login(LoginRequest request) {

        // 사용자 조회 실패와 비밀번호 불일치는 서로 다른 인증 예외로 구분한다.
        // 두 예외의 응답 메시지는 같지만 오류 코드와 HTTP 상태는 다르다.
        User user = userRepository.findByUsername(request.username())
                .orElseThrow(() ->
                        new AuthenticationUserNotFoundException());

        // BCrypt는 해시를 생성할 때마다 솔트가 달라지므로 matches로 검증한다.
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new AuthenticationFailedException();
        }

        // 로그인에 성공한 유저 정보를 Mapper를 통해 DTO로 변환하여 반환한다.
        // 비밀번호는 외부에 노출하지 않도록 DTO에 포함하지 않는다.
        return userMapper.toDto(user);
    }
}
