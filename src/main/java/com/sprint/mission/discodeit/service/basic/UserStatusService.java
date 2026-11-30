package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.dto.userStatus.*;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Transactional
public class UserStatusService {
    private final UserStatusRepository userStatusRepository;
    private final UserRepository userRepository;
    private final UserStatusMapper mapper;

    public UserStatusDto create(UserStatusCreateRequest createRequest) {
        UUID userId = createRequest.userId();
        Instant lastActiveTime = createRequest.lastActiveTime();

        User user = this.userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("사용자 접속 상태를 생성할 사용자가 존재하지 않습니다."));
        if (this.userStatusRepository.findByUserId(userId).isPresent()) {
            throw new IllegalStateException("사용자 접속 상태가 이미 존재합니다.");
        }

        UserStatus userStatus = new UserStatus(user, lastActiveTime);
        this.userStatusRepository.save(userStatus);
        return mapper.toDto(userStatus);
    }

    @Transactional(readOnly = true)
    public UserStatusDto findById(UUID id) {
        UserStatus userStatus = this.userStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("사용자 접속 상태가 존재하지 않습니다."));
        return mapper.toDto(userStatus);
    }

    @Transactional(readOnly = true)
    public UserStatusDto findByUserId(UUID userId) {
        UserStatus userStatus = this.userStatusRepository.findByUserId(userId)
                .orElseThrow(() -> new NoSuchElementException("사용자 접속 상태가 존재하지 않습니다."));
        return mapper.toDto(userStatus);
    }

    @Transactional(readOnly = true)
    public List<UserStatusDto> findAll() {
        return this.userStatusRepository.findAll()
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    public UserStatusDto update(UUID id, UserStatusUpdateRequest updateRequest) {
        Instant lastActiveTime = updateRequest.newLastActiveAt();

        UserStatus userStatus = this.userStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("사용자 접속 상태가 존재하지 않습니다."));
        userStatus.update(lastActiveTime);
        return mapper.toDto(userStatus);
    }

    public UserStatusDto updateByUserId(UUID userId, UserStatusUpdateRequest updateRequest) {
        Instant lastActiveTime = updateRequest.newLastActiveAt();

        UserStatus userStatus = this.userStatusRepository.findByUserId(userId)
                .orElseThrow(() -> new NoSuchElementException("사용자 접속 상태가 존재하지 않습니다."));
        userStatus.update(lastActiveTime);
        return mapper.toDto(userStatus);
    }

    public void delete(UUID id) {
        UserStatus userStatus = this.userStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("사용자 접속 상태가 존재하지 않습니다."));
        this.userStatusRepository.delete(userStatus);
    }
}
