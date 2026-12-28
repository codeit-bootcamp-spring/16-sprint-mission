package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.exception.userstatus.DuplicateUserStatusException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusNotFoundException;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.UserStatusService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class BasicUserStatusService implements UserStatusService {
    private final UserStatusRepository userStatusRepository;
    private final UserRepository userRepository;
    private final UserStatusMapper mapper;

    @Override
    public UserStatusDto create(UserStatusCreateRequest createRequest) {
        UUID userId = createRequest.userId();
        Instant lastActiveTime = createRequest.lastActiveTime();

        log.debug("[UserStatus] 사용자 상태 생성 시작 - userId={}, lastActiveTime={}", userId, lastActiveTime);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> UserNotFoundException.withId(userId));

        if (userStatusRepository.existsByUserId(userId)) {
            throw DuplicateUserStatusException.withUserId(userId);
        }

        UserStatus userStatus = new UserStatus(user, lastActiveTime);
        UserStatus savedUserStatus = userStatusRepository.save(userStatus);

        log.info("[UserStatus] 사용자 상태 생성 완료 - userStatusId={}, userId={}, lastActiveTime={}",
                savedUserStatus.getId(), userId, lastActiveTime);
        return mapper.toDto(savedUserStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public UserStatusDto findById(UUID id) {
        log.debug("[UserStatus] 단건 조회 요청 - userStatusId={}", id);

        UserStatus userStatus = userStatusRepository.findById(id)
                .orElseThrow(() -> UserStatusNotFoundException.withId(id));

        return mapper.toDto(userStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public UserStatusDto findByUserId(UUID userId) {
        log.debug("[UserStatus] 사용자 ID 기반 상태 조회 요청 - userId={}", userId);

        UserStatus userStatus = userStatusRepository.findByUserId(userId)
                .orElseThrow(() -> UserStatusNotFoundException.withUserId(userId));

        return mapper.toDto(userStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserStatusDto> findAll() {
        log.debug("[UserStatus] 전체 상태 목록 조회 요청");

        List<UserStatusDto> results = userStatusRepository.findAll()
                .stream()
                .map(mapper::toDto)
                .toList();

        log.debug("[UserStatus] 전체 상태 목록 조회 완료 - count={}", results.size());
        return results;
    }

    @Override
    public UserStatusDto update(UUID id, UserStatusUpdateRequest updateRequest) {
        Instant lastActiveTime = updateRequest.newLastActiveAt();
        log.debug("[UserStatus] 사용자 상태 갱신 시작 - userStatusId={}, newLastActiveAt={}", id, lastActiveTime);

        UserStatus userStatus = userStatusRepository.findById(id)
                .orElseThrow(() -> UserStatusNotFoundException.withId(id));

        userStatus.update(lastActiveTime);

        // 빈번한 접속/활동 시간 갱신이므로 운영 로그 과부하 방지를 위해 DEBUG로 기록
        log.debug("[UserStatus] 사용자 상태 갱신 완료 - userStatusId={}, lastActiveAt={}", id, lastActiveTime);
        return mapper.toDto(userStatus);
    }

    @Override
    public UserStatusDto updateByUserId(UUID userId, UserStatusUpdateRequest updateRequest) {
        Instant lastActiveTime = updateRequest.newLastActiveAt();
        log.debug("[UserStatus] 사용자 ID 기반 상태 갱신 시작 - userId={}, newLastActiveAt={}", userId, lastActiveTime);

        UserStatus userStatus = userStatusRepository.findByUserId(userId)
                .orElseThrow(() -> UserStatusNotFoundException.withUserId(userId));

        userStatus.update(lastActiveTime);

        log.debug("[UserStatus] 사용자 ID 기반 상태 갱신 완료 - userId={}, lastActiveAt={}", userId, lastActiveTime);
        return mapper.toDto(userStatus);
    }

    @Override
    public void delete(UUID id) {
        log.debug("[UserStatus] 사용자 상태 삭제 시작 - userStatusId={}", id);

        UserStatus userStatus = userStatusRepository.findById(id)
                .orElseThrow(() -> UserStatusNotFoundException.withId(id));

        userStatusRepository.delete(userStatus);

        log.info("[UserStatus] 사용자 상태 삭제 완료 - userStatusId={}", id);
    }
}
