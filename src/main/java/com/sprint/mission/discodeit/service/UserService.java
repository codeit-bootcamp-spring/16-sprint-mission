package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.dto.response.UserStatusDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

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
    public UserDto create(UserCreateRequest request, MultipartFile profile) {
        if (request == null) throw new IllegalArgumentException("사용자 정보가 없습니다.");
        validate(request.username(), request.email(), request.password());
        String username = request.username().trim();
        String email = request.email().trim();
        if (userRepository.existsByUsernameIgnoreCase(username) ||
                userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("이미 사용 중인 사용자 이름 또는 이메일입니다.");
        }
        User user = new User(username, email, encoder.encode(request.password()));
        user.setStatus(new UserStatus(Instant.now()));
        if (profile != null && !profile.isEmpty()) {
            user.setProfile(binaryContentService.save(profile));
        }
        return mapper.toDto(userRepository.save(user));
    }

    @Transactional
    public UserDto update(UUID userId, UserUpdateRequest request, MultipartFile profile) {
        if (request == null) throw new IllegalArgumentException("사용자 수정 정보가 없습니다.");
        User user = requireUser(userId);
        String newName = request.newUsername() == null ? user.getUsername() : request.newUsername().trim();
        String newEmail = request.newEmail() == null ? user.getEmail() : request.newEmail().trim();
        validate(newName, newEmail, request.newPassword() == null ? "existing" : request.newPassword());
        if (!user.getUsername().equalsIgnoreCase(newName) && userRepository.existsByUsernameIgnoreCase(newName)) {
            throw new IllegalArgumentException("이미 사용 중인 사용자 이름입니다.");
        }
        if (!user.getEmail().equalsIgnoreCase(newEmail) && userRepository.existsByEmailIgnoreCase(newEmail)) {
            throw new IllegalArgumentException("이미 사용 중인 이메일입니다.");
        }
        String encodedPassword = request.newPassword() == null ? null : encoder.encode(request.newPassword());
        user.update(newName, newEmail, encodedPassword);
        if (profile != null && !profile.isEmpty()) user.setProfile(binaryContentService.save(profile));
        return mapper.toDto(user);
    }

    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        return userRepository.findAllByOrderByUsernameAsc().stream().map(mapper::toDto).toList();
    }

    @Transactional
    public void delete(UUID id) {
        userRepository.delete(requireUser(id));
    }

    @Transactional
    public UserStatusDto updateStatus(UUID userId, UserStatusUpdateRequest request) {
        if (request == null || request.newLastActiveAt() == null) {
            throw new IllegalArgumentException("접속 시간이 필요합니다.");
        }
        UserStatus status = statusRepository.findByUser_Id(userId).orElseThrow(() ->
                new ResourceNotFoundException("사용자 상태가 없습니다."));
        status.update(request.newLastActiveAt());
        return statusMapper.toDto(status);
    }

    @Transactional(readOnly = true)
    public UserDto login(String username, String password) {
        if (username == null || password == null) throw new IllegalArgumentException("로그인 정보가 필요합니다.");
        User user = userRepository.findByUsername(username).orElseThrow(() ->
                new ResourceNotFoundException("사용자를 찾을 수 없습니다."));
        if (!encoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }
        return mapper.toDto(user);
    }

    private User requireUser(UUID id) {
        return userRepository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("사용자를 찾을 수 없습니다."));
    }

    private void validate(String username, String email, String password) {
        if (username == null || username.isBlank() || username.length() > 50 ||
                email == null || !email.contains("@") || email.length() > 100 ||
                password == null || password.isBlank()) {
            throw new IllegalArgumentException("사용자 이름, 이메일, 비밀번호를 확인하세요.");
        }
    }
}
