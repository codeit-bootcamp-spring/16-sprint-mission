package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import lombok.RequiredArgsConstructor;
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
public class BasicUserService implements UserService {

    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;


    @Override
    public UserDto create(UserCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("사용자 생성 요청은 null일 수 없습니다.");
        }

        validateUsername(request.username());
        validatePassword(request.password());
        validateEmail(request.email());

        if (userRepository.existsByUsernameIgnoreCase(request.username())) {
            throw new IllegalArgumentException("이미 사용 중인 사용자 이름입니다.");
        }

        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }

        BinaryContent profile = null;
        BinaryContentCreateRequest profileRequest = request.profileImage();

        if (profileRequest != null) {
            profile = new BinaryContent(
                    profileRequest.fileName(),
                    profileRequest.contentType(),
                    profileRequest.data()
            );
            profile = binaryContentRepository.save(profile);
        }

        User user = new User(
                request.username(),
                request.email(),
                request.password(),
                profile
        );
        new UserStatus(user, Instant.now());
        return toDto(userRepository.save(user));
    }

    private UserDto toDto(User user) {
        UserStatus status = user.getStatus();
        boolean online = status != null && status.isOnline();

        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getProfileId(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                online
        );
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto findById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("사용자를 찾을 수 없습니다."));

        return toDto(user);
    }


    @Override
    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        return userRepository.findAll().stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public UserDto update(UserUpdateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("사용자 수정 요청은 null일 수 없습니다.");
        }

        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("사용자를 찾을 수 없습니다."));

        String username = request.username() == null ? user.getUsername() : request.username();
        String email = request.email() == null ? user.getEmail() : request.email();
        String password = request.password() == null ? user.getPassword() : request.password();

        validateUsername(username);
        validatePassword(password);
        validateEmail(email);

        if (userRepository.existsByUsernameIgnoreCaseAndIdNot(username, user.getId())) {
            throw new IllegalArgumentException("이미 사용 중인 사용자 이름입니다.");
        }

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, user.getId())) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }

        BinaryContent profile = user.getProfile();
        UUID oldProfileId = user.getProfileId();
        BinaryContentCreateRequest profileRequest = request.profileImage();

        if (profileRequest != null) {
            profile = new BinaryContent(
                    profileRequest.fileName(),
                    profileRequest.contentType(),
                    profileRequest.data()
            );
            profile = binaryContentRepository.save(profile);
        }

        user.update(username, email, password, profile);
        userRepository.flush();
        if (profileRequest != null && oldProfileId != null) {
            binaryContentRepository.deleteUnreferencedByIds(List.of(oldProfileId));
        }

        return toDto(user);
    }

    @Override
    public void delete(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("사용자를 찾을 수 없습니다."));

        UUID profileId = user.getProfileId();
        userRepository.delete(user);
        if (profileId != null) {
            binaryContentRepository.deleteUnreferencedByIds(List.of(profileId));
        }
    }

    private void validateEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("이메일은 비어 있을 수 없습니다.");
        }

        String emailPattern = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        if (!email.matches(emailPattern)) {
            throw new IllegalArgumentException("올바른 이메일 형식이 아닙니다: " + email);
        }
    }

    private void validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("사용자 이름은 비어 있을 수 없습니다.");
        }
    }

    private void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("비밀번호는 비어 있을 수 없습니다.");
        }
    }
}
