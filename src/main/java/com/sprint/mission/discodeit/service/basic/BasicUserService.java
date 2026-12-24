package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.dto.UserUpdateRequest;

import java.time.Instant;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class BasicUserService implements UserService {

    private final UserRepository userRepository;
    private final BinaryContentService binaryContentService;
    private final UserDtoReader userDtoReader;
    private final UserMapper userMapper;
    private final AccountPasswords accountPasswords;


    @Override
    public UserDto create(UserCreateRequest request) {
        if (request == null) {
            throw new InvalidInputException("사용자 생성 요청은 null일 수 없습니다.");
        }

        validateUsername(request.username());
        validatePassword(request.password());
        validateEmail(request.email());

        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw UserAlreadyExistsException.forUsername();
        }

        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw UserAlreadyExistsException.forEmail();
        }

        BinaryContent profile = null;
        BinaryContentCreateRequest profileRequest = request.profileImage();
        log.debug("사용자 생성 처리 profileProvided={}", profileRequest != null);

        if (profileRequest != null) {
            profile = binaryContentService.create(profileRequest);
        }

        User user = new User(
                request.username(),
                request.email(),
                accountPasswords.encode(request.password()),
                profile
        );
        new UserStatus(user, Instant.now());
        return userMapper.toDto(userRepository.saveAndFlush(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto findById(UUID id) {
        return userDtoReader.findById(id);
    }


    @Override
    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        return userDtoReader.findAll();
    }

    @Override
    public UserDto update(UserUpdateRequest request) {
        if (request == null) {
            throw new InvalidInputException("사용자 수정 요청은 null일 수 없습니다.");
        }

        log.debug("사용자 수정 처리 userId={} profileProvided={}", request.userId(), request.profileImage() != null);
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new UserNotFoundException(request.userId()));

        String username = request.username() == null ? user.getUsername() : request.username();
        String email = request.email() == null ? user.getEmail() : request.email();

        validateUsername(username);
        String password = user.getPassword();
        if (request.password() != null) {
            validatePassword(request.password());
            password = accountPasswords.encode(request.password());
        }
        validateEmail(email);

        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(username, user.getId())) {
            throw UserAlreadyExistsException.forUsername();
        }

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, user.getId())) {
            throw UserAlreadyExistsException.forEmail();
        }

        BinaryContent profile = user.getProfile();
        UUID oldProfileId = user.getProfileId();
        BinaryContentCreateRequest profileRequest = request.profileImage();

        if (profileRequest != null) {
            profile = binaryContentService.create(profileRequest);
        }

        user.update(username, email, password, profile);
        userRepository.flush();
        if (profileRequest != null && oldProfileId != null) {
            binaryContentService.deleteUnreferencedByIds(List.of(oldProfileId));
        }

        return userDtoReader.findById(user.getId());
    }

    @Override
    public void delete(UUID id) {
        log.debug("사용자 삭제 처리 userId={}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        UUID profileId = user.getProfileId();
        userRepository.delete(user);
        if (profileId != null) {
            binaryContentService.deleteUnreferencedByIds(List.of(profileId));
        }
    }

    private void validateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidInputException("이메일은 비어 있을 수 없습니다.");
        }

        String emailPattern = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        if (!email.matches(emailPattern)) {
            throw new InvalidInputException("올바른 이메일 형식이 아닙니다: " + email);
        }
    }

    private void validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new InvalidInputException("사용자 이름은 비어 있을 수 없습니다.");
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new InvalidInputException("비밀번호는 비어 있을 수 없습니다.");
        }
    }
}
