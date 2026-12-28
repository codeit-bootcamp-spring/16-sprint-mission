
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.dto.response.UserStatusDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.user.LoginFailedException;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserStatusRepository statusRepository;
    private final BinaryContentService binaryContentService;
    private final UserMapper mapper;
    private final UserStatusMapper statusMapper;
    private final BCryptPasswordEncoder encoder;

    @Transactional
    public UserDto create(
        UserCreateRequest request,
        MultipartFile profile
    ) {
        log.debug("사용자 생성 시작");

        if (request == null) {
            throw new InvalidRequestException("request", null);
        }

        validate(
            request.username(),
            request.email(),
            request.password()
        );

        String username = request.username().trim();
        String email = request.email().trim();

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new UserAlreadyExistException(
                "username",
                username
            );
        }

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new UserAlreadyExistException(
                "email",
                email
            );
        }

        User user = new User(
            username,
            email,
            encoder.encode(request.password())
        );

        user.setStatus(new UserStatus(Instant.now()));

        if (profile != null && !profile.isEmpty()) {
            user.setProfile(binaryContentService.save(profile));
        }

        User savedUser = userRepository.save(user);

        log.info(
            "사용자 생성 완료: userId={}",
            savedUser.getId()
        );

        return mapper.toDto(savedUser);
    }

    @Transactional
    public UserDto update(
        UUID userId,
        UserUpdateRequest request,
        MultipartFile profile
    ) {
        log.debug("사용자 수정 시작: userId={}", userId);

        if (request == null) {
            throw new InvalidRequestException("request", null);
        }

        User user = requireUser(userId);

        String username = request.newUsername() == null
            ? user.getUsername()
            : request.newUsername().trim();

        String email = request.newEmail() == null
            ? user.getEmail()
            : request.newEmail().trim();

        String password = request.newPassword() == null
            ? user.getPassword()
            : request.newPassword();

        validate(username, email, password);

        if (!user.getUsername().equalsIgnoreCase(username)
            && userRepository.existsByUsernameIgnoreCase(username)) {
            throw new UserAlreadyExistException(
                "username",
                username
            );
        }

        if (!user.getEmail().equalsIgnoreCase(email)
            && userRepository.existsByEmailIgnoreCase(email)) {
            throw new UserAlreadyExistException(
                "email",
                email
            );
        }

        String encodedPassword = request.newPassword() == null
            ? null
            : encoder.encode(request.newPassword());

        user.update(username, email, encodedPassword);

        if (profile != null && !profile.isEmpty()) {
            BinaryContent oldProfile = user.getProfile();
            BinaryContent newProfile = binaryContentService.save(profile);

            user.setProfile(newProfile);
            userRepository.flush();

            if (oldProfile != null) {
                binaryContentService.deleteMetadata(oldProfile);
            }
        }

        log.info("사용자 수정 완료: userId={}", userId);

        return mapper.toDto(user);
    }

    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        log.debug("사용자 목록 조회");

        return userRepository.findAllByOrderByUsernameAsc()
            .stream()
            .map(mapper::toDto)
            .toList();
    }

    @Transactional
    public void delete(UUID userId) {
        log.debug("사용자 삭제 시작: userId={}", userId);

        User user = requireUser(userId);
        BinaryContent oldProfile = user.getProfile();

        userRepository.delete(user);
        userRepository.flush();

        if (oldProfile != null) {
            binaryContentService.deleteMetadata(oldProfile);
        }

        log.info("사용자 삭제 완료: userId={}", userId);
    }

    @Transactional
    public UserStatusDto updateStatus(
        UUID userId,
        UserStatusUpdateRequest request
    ) {
        if (request == null || request.newLastActiveAt() == null) {
            throw new InvalidRequestException(
                "newLastActiveAt",
                null
            );
        }

        UserStatus status = statusRepository.findByUser_Id(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));

        status.update(request.newLastActiveAt());

        log.debug("사용자 접속 상태 변경: userId={}", userId);

        return statusMapper.toDto(status);
    }

    @Transactional(readOnly = true)
    public UserDto login(String username, String password) {
        log.debug("로그인 검증 시작");

        if (username == null || password == null
            || username.isBlank() || password.isBlank()) {
            throw new InvalidRequestException(
                "loginRequest",
                "missing credentials"
            );
        }

        User user = userRepository.findByUsername(username)
            .orElseThrow(LoginFailedException::new);

        if (!encoder.matches(password, user.getPassword())) {
            log.warn("로그인 검증 실패");
            throw new LoginFailedException();
        }

        log.info("로그인 성공: userId={}", user.getId());

        return mapper.toDto(user);
    }

    private User requireUser(UUID userId) {
        if (userId == null) {
            throw new InvalidRequestException("userId", null);
        }

        return userRepository.findById(userId)
            .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private void validate(
        String username,
        String email,
        String password
    ) {
        if (username == null
            || username.isBlank()
            || username.length() > 50) {
            throw new InvalidRequestException(
                "username",
                "invalid value"
            );
        }

        if (email == null
            || email.isBlank()
            || email.length() > 100
            || !email.contains("@")) {
            throw new InvalidRequestException(
                "email",
                "invalid value"
            );
        }

        if (password == null || password.isBlank()) {
            throw new InvalidRequestException(
                "password",
                "invalid value"
            );
        }
    }
}
