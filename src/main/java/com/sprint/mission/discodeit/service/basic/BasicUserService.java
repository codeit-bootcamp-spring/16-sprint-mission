package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.DataCleanupService;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class BasicUserService implements UserService {

    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final DataCleanupService dataCleanupService;
    private final BinaryContentStorage binaryContentStorage;
    private final UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = IOException.class)
    public UserDto createUser(
            UserCreateRequest dto,
            MultipartFile profile
    ) throws IOException {
        validateUsernameDuplicate(dto.username(), null);
        validateEmailDuplicate(dto.email(), null);

        User user = new User(
                dto.username(),
                dto.password(),
                dto.email()
        );

        if (profile != null && !profile.isEmpty()) {
            BinaryContent binaryContent = saveProfile(profile);

            user.changeProfile(binaryContent);
        }

        User savedUser = userRepository.save(user);

        return userMapper.userToUserDto(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto findUser(UUID userId) {
        User user = findUserEntity(userId);

        return userMapper.userToUserDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto> findAllUsers() {
        return userMapper.usersToUserDtos(
                userRepository.findAll()
        );
    }

    @Override
    @Transactional(rollbackFor = IOException.class)
    public UserDto updateUser(
            UUID userId,
            UserUpdateRequest dto,
            MultipartFile profile
    ) throws IOException {
        User user = findUserEntity(userId);

        if (dto.newUsername() != null) {
            validateUsernameDuplicate(dto.newUsername(), userId);
            user.changeUsername(dto.newUsername());
        }

        if (dto.newEmail() != null) {
            validateEmailDuplicate(dto.newEmail(), userId);
            user.changeEmail(dto.newEmail());
        }

        if (dto.newPassword() != null) {
            user.changePassword(dto.newPassword());
        }

        if (profile != null && !profile.isEmpty()) {
            BinaryContent newProfile = saveProfile(profile);

            user.changeProfile(newProfile);
        }

        return userMapper.userToUserDto(user);
    }

    @Override
    @Transactional
    public void deleteUser(UUID userId) {
        dataCleanupService.deleteUserData(userId);
    }

    private BinaryContent saveProfile(
            MultipartFile profile
    ) throws IOException {
        BinaryContent binaryContent = new BinaryContent(
                profile.getOriginalFilename(),
                profile.getSize(),
                profile.getContentType()
        );

        BinaryContent savedBinaryContent =
                binaryContentRepository.save(binaryContent);

        binaryContentStorage.put(
                savedBinaryContent.getId(),
                profile.getBytes()
        );

        return savedBinaryContent;
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.USER_NOT_FOUND, userId)
                );
    }

    private void validateUsernameDuplicate(
            String username,
            UUID excludeUserId
    ) {
        boolean duplicated = excludeUserId == null
                ? userRepository.existsByUsername(username)
                : userRepository.existsByUsernameAndIdNot(username, excludeUserId);

        if (duplicated) {
            throw new BusinessLogicException(ExceptionCode.USERNAME_ALREADY_EXISTS);
        }
    }

    private void validateEmailDuplicate(
            String email,
            UUID excludeUserId
    ) {
        if (email == null) {
            return;
        }

        boolean duplicated = excludeUserId == null
                ? userRepository.existsByEmail(email)
                : userRepository.existsByEmailAndIdNot(email, excludeUserId);

        if (duplicated) {
            throw new BusinessLogicException(ExceptionCode.EMAIL_ALREADY_EXISTS);
        }
    }
}
