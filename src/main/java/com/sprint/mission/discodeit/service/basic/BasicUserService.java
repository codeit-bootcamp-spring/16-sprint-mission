package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class BasicUserService implements UserService {
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public UserDto.Response create(UserDto.CreateRequest request, BinaryContentDto.Request profile) {
        log.debug("유저 생성 시작: username={}", request.getUsername());
        if (userRepository.existsByUsernameOrEmail(request.getUsername(), request.getEmail())) {
            throw new UserAlreadyExistsException(Map.of("username", request.getUsername(),
                    "email", request.getEmail()));
        }
        User newUser = userMapper.toEntity(request);
        if (profile != null) {
            newUser.setProfile(saveProfile(profile));
        }
        new UserStatus().addUser(newUser); // 유저 저장 시 cascade로 함께 저장됨
        User savedUser = userRepository.save(newUser);
        log.info("유저 생성 완료: username={}, userId={}", newUser.getUsername(), savedUser.getId());
        return userMapper.toDto(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public User find(UUID userId) {
        log.debug("유저 조회 시작: userId={}", userId);
        User findUser = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(Map.of("userId", userId)));
        log.debug("유저 조회 완료: userId={}", userId);
        return findUser;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto.Response> findAll() {
        log.debug("유저 전체 조회 시작");
        List<User> userList = userRepository.findAll();
        log.debug("유저 전체 조회 종료: userCount={}", userList.size());
        return userMapper.toDtoList(userList);
    }

    @Override
    @Transactional
    public UserDto.Response update(UUID id, BinaryContentDto.Request profile, UserDto.UpdateRequest request) {
        log.debug("유저 업데이트 시작: username={}, userId={}", request.getNewUsername(), id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(Map.of("userId", id)));

        if (request.getNewUsername() != null && userRepository.existsByUsernameAndIdNot(request.getNewUsername(), id)) {
            throw new UserAlreadyExistsException(Map.of("userId", id, "duplicateField", "username"));
        }
        if (request.getNewEmail() != null && userRepository.existsByEmailAndIdNot(request.getNewEmail(), id)) {
            throw new UserAlreadyExistsException(Map.of("userId", id, "duplicateField", "email"));
        }

        user.update(request.getNewUsername(), request.getNewEmail(), request.getNewPassword());
        if (profile != null) {
            user.setProfile(saveProfile(profile));
        }
        User updatedUser = userRepository.save(user);
        log.info("유저 업데이트 완료: userId={}", id);
        return userMapper.toDto(updatedUser);
    }

    @Override
    @Transactional
    public void delete(UUID userId) {
        log.debug("유저 삭제 시작: userId={}", userId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(Map.of("userId", userId)));

        userRepository.deleteById(userId);
        log.info("유저 삭제 완료: userId={}", userId);
    }

    // 메타데이터를 우선적으로 만들어야 키가 생성 -> 메타 데이터 저장 먼저 그 이후에 바이트 데이터 영속화
    private BinaryContent saveProfile(BinaryContentDto.Request profile) {
        BinaryContent binaryContent = binaryContentRepository.save(
                new BinaryContent(profile.getFilename(), profile.getSize(), profile.getContentType()));
        binaryContentStorage.put(binaryContent.getId(), profile.getBytes());
        return binaryContent;
    }
}
