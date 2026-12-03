package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicUserService implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final BinaryContentStorage binaryContentStorage;

    @Override
    @Transactional
    public UserDto create(UserCreateRequest request, MultipartFile profile) {
        if (userRepository.existsByUsername(request.username())) {
            throw new InvalidRequestException("사용 중인 이름");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new InvalidRequestException("사용 중인 이메일");
        }

        User user = new User(request.username(), request.password(), request.email());
        applyProfile(user, profile);
        user.createStatus(Instant.now());

        return userMapper.toDto(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto findById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("유저를 찾을 수 없음"));

        return userMapper.toDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> findAll() {
        return userRepository.findAll().stream().map(userMapper::toDto).toList();
    }

    @Override
    @Transactional
    public UserDto update(UserUpdateRequest request, MultipartFile profile) {
        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("유저를 찾을 수 없음"));

        if (request.newEmail() != null
                && userRepository.existsByEmailAndIdNot(request.newEmail(), request.userId())) {
            throw new InvalidRequestException("사용 중인 이메일");
        }

        if (request.newUsername() != null
                && userRepository.existsByUsernameAndIdNot(request.newUsername(), request.userId())) {
            throw new InvalidRequestException("사용 중인 이름");
        }

        user.update(request.newUsername(), request.newPassword(), request.newEmail());
        applyProfile(user, profile);

        return userMapper.toDto(user);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("유저를 찾을 수 없음"));

        userRepository.delete(user);
    }

    private void applyProfile(User user, MultipartFile profile) {
        if (profile == null || profile.isEmpty()) {
            return;
        }

        byte[] bytes;
        try {
            bytes = profile.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("프로필 파일을 읽을 수 없습니다.", e);
        }

        BinaryContent binaryContent = new BinaryContent(
                profile.getOriginalFilename(), profile.getContentType(), bytes.length);
        binaryContentStorage.put(binaryContent.getId(), bytes);
        user.updateProfile(binaryContent);
    }
}