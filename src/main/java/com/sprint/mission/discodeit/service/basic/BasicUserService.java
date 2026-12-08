package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class BasicUserService implements UserService {
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;

    @Override
    @Transactional
    public User create(User newUser, BinaryContentDto.Request profile) {
        if (userRepository.existsByUsernameOrEmail(newUser.getUsername(), newUser.getEmail())) {
            throw new IllegalStateException("중복된 회원명 또는 이메일");
        }
        if (profile != null) {
            newUser.setProfile(saveProfile(profile));
        }
        new UserStatus().addUser(newUser); // 유저 저장 시 cascade로 함께 저장됨
        return userRepository.save(newUser);
    }

    @Override
    @Transactional(readOnly = true)
    public User find(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("해당 id를 가진 유저를 찾을 수 없음"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Override
    @Transactional
    public User update(UUID id, BinaryContentDto.Request profile, UserDto.Request request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("해당 id를 가진 유저를 찾을 수 없음"));

        if (request.getUsername() != null && userRepository.existsByUsernameAndIdNot(request.getUsername(), id)) {
            throw new IllegalStateException("중복된 유저명");
        }
        if (request.getEmail() != null && userRepository.existsByEmailAndIdNot(request.getEmail(), id)) {
            throw new IllegalStateException("중복된 이메일");
        }

        user.update(request.getUsername(), request.getEmail(), request.getPassword());
        if (profile != null) {
            user.setProfile(saveProfile(profile));
        }
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public void delete(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("해당 id를 가진 유저를 찾을 수 없음"));

        userRepository.deleteById(userId);
    }

    // 메타데이터를 우선적으로 만들어야 키가 생성 -> 메타 데이터 저장 먼저 그 이후에 바이트 데이터 영속화
    private BinaryContent saveProfile(BinaryContentDto.Request profile) {
        BinaryContent binaryContent = binaryContentRepository.save(
                new BinaryContent(profile.getFilename(), profile.getSize(), profile.getContentType()));
        binaryContentStorage.put(binaryContent.getId(), profile.getBytes());
        return binaryContent;
    }
}
