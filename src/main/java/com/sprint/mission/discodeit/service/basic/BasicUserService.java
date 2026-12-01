package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.user.*;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

@RequiredArgsConstructor
@Service
@Transactional
public class BasicUserService implements UserService {
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final UserStatusRepository userStatusRepository;
    private final ReadStatusRepository readStatusRepository;
    private final BinaryContentStorage storage;
    private final UserMapper mapper;

    @Override
    public UserDto create(UserCreateRequest createRequest, MultipartFile profileImage) {
        String name = createRequest.username();
        String email = createRequest.email();
        String password = createRequest.password();

        this.userRepository.findByUsername(name).ifPresent((existingUser) -> {
            throw new IllegalArgumentException("이미 같은 이름의 사용자가 존재합니다. 이름: %s".formatted(existingUser.getUsername()));
        });
        this.userRepository.findByEmail(email).ifPresent((existingUser) -> {
            throw new IllegalArgumentException("이미 같은 이메일의 사용자가 존재합니다. 이메일: %s".formatted(existingUser.getEmail()));
        });

        User user = new User(name, email, password);

        if (profileImage != null && !profileImage.isEmpty()) {
            BinaryContent binaryContent = new BinaryContent(
                    profileImage.getOriginalFilename(),
                    profileImage.getSize(),
                    profileImage.getContentType());
            this.binaryContentRepository.save(binaryContent);

            try {
                this.storage.put(binaryContent.getId(), profileImage.getBytes());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            user.setProfile(binaryContent);
        }
        this.userRepository.save(user);

        UserStatus userStatus = new UserStatus(user, Instant.now());
        this.userStatusRepository.save(userStatus);

        return mapper.toDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto findById(UUID id) {
        User user = this.userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("사용자가 존재하지 않습니다."));
        return mapper.toDto(user);
    }

    @Transactional(readOnly = true)
    @Override
    public List<UserDto> findAll() {
        return this.userRepository.findAll()
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    @Override
    public UserDto update(UUID userId, UserUpdateRequest updateRequest, MultipartFile profileImage) {
        User user = this.userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("수정할 사용자가 존재하지 않습니다."));
        String newName = updateRequest.newUsername();
        String newEmail = updateRequest.newEmail();
        String newPassword = updateRequest.newPassword();

        this.userRepository.findByUsername(newName).ifPresent((existingUser) -> {
            if (!existingUser.getId().equals(userId))
                throw new IllegalArgumentException("이미 수정할 이름과 같은 이름의 사용자가 존재합니다. 이름: %s".formatted(existingUser.getUsername()));
        });
        this.userRepository.findByEmail(newEmail).ifPresent((existingUser) -> {
            if (!existingUser.getId().equals(userId))
                throw new IllegalArgumentException("이미 수정할 이메일과 같은 이메일의 사용자가 존재합니다. 이메일: %s".formatted(existingUser.getEmail()));
        });

        user.update(newName, newEmail, newPassword);

        if (profileImage != null && !profileImage.isEmpty()) {
            String fileName = profileImage.getOriginalFilename();
            Long size = profileImage.getSize();
            String contentType = profileImage.getContentType();
            BinaryContent binaryContent = new BinaryContent(fileName, size, contentType);
            this.binaryContentRepository.save(binaryContent);

            try {
                this.storage.put(binaryContent.getId(), profileImage.getBytes());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            user.setProfile(binaryContent);
        }
        return mapper.toDto(user);
    }

    @Override
    public void delete(UUID id) {
        User user = this.userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("삭제할 사용자가 존재하지 않습니다."));

        if (user.getProfile() != null) {
            user.setProfile(null);
        }

        this.readStatusRepository.deleteAll(this.readStatusRepository.findAllByUserId(id));
        this.userRepository.delete(user);
    }
}
