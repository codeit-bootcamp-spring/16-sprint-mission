package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.UserStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicUserStatusService implements UserStatusService {
    private final UserRepository userRepository;
    private final UserStatusRepository userStatusRepository;

    @Override
    @Transactional
    public UserStatus create(UserStatusDto.Request request) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new NoSuchElementException("해당 id의 유저는 존재하지 않음"));

        if (userStatusRepository.findByUserId(request.getUserId()).isPresent()) {
            throw new IllegalStateException("해당 id의 user status는 이미 존재함");
        }

        UserStatus newStatus = new UserStatus();
        newStatus.addUser(user);
        return userStatusRepository.save(newStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public UserStatus find(UUID statusId) {
        return userStatusRepository.findById(statusId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 user status는 존재하지 않음"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserStatus> findAll() {
        return userStatusRepository.findAll();
    }

    @Override
    @Transactional
    public UserStatus update(UUID statusId, UserDto.UpdateReq request) {
        if (request.getNewLastActiveAt() == null) {
            throw new IllegalArgumentException("최근 활동 시간에 적절치 못한 값이 들어옴");
        }

        UserStatus userStatus = userStatusRepository.findById(statusId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 user status는 존재하지 않음"));

        userStatus.update(request.getNewLastActiveAt());
        return userStatusRepository.save(userStatus);
    }

    @Override
    @Transactional
    public UserStatus updateByUserId(UUID userId, Instant newLastActiveAt) {
        if (newLastActiveAt == null) {
            throw new IllegalArgumentException("최근 활동 시간에 적절치 못한 값이 들어옴");
        }

        if (!userRepository.existsById(userId)) {
            throw new NoSuchElementException("해당 id의 유저는 존재하지 않음");
        }

        UserStatus userStatus = userStatusRepository.findByUserId(userId)
                .orElseThrow(() -> new NoSuchElementException("해당 유저의 user status는 존재하지 않음"));

        userStatus.update(newLastActiveAt);
        return userStatusRepository.save(userStatus);
    }

    @Override
    @Transactional
    public void delete(UUID statusId) {
        UserStatus userStatus = userStatusRepository.findById(statusId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 user status는 존재하지 않음"));
        userStatusRepository.delete(userStatus);
    }
}
