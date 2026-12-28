package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusAlreadyExistsException;
import com.sprint.mission.discodeit.exception.userstatus.UserStatusNotFoundException;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.UserStatusService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicUserStatusService implements UserStatusService {
    private final UserRepository userRepository;
    private final UserStatusRepository userStatusRepository;
    private final UserStatusMapper userStatusMapper;

    @Override
    @Transactional
    public UserStatus create(UserStatusDto.Request request) {
        log.debug("유저 상태 생성 시작: userId={}", request.getUserId());
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException(Map.of("userId", request.getUserId())));

        if (userStatusRepository.findByUserId(request.getUserId()).isPresent()) {
            throw new UserStatusAlreadyExistsException(Map.of("userId", request.getUserId()));
        }

        UserStatus newStatus = new UserStatus();
        newStatus.addUser(user);
        UserStatus savedStatus = userStatusRepository.save(newStatus);
        log.info("유저 상태 생성 완료: userStatusId={}, userId={}", savedStatus.getId(), user.getId());
        return savedStatus;
    }

    @Override
    @Transactional(readOnly = true)
    public UserStatus find(UUID statusId) {
        UserStatus userStatus = userStatusRepository.findById(statusId)
                .orElseThrow(() -> new UserStatusNotFoundException(Map.of("statusId", statusId)));
        log.debug("유저 상태 조회 완료: userStatusId={}", statusId);
        return userStatus;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserStatus> findAll() {
        List<UserStatus> userStatuses = userStatusRepository.findAll();
        log.debug("유저 상태 전체 조회 완료: userStatusCount={}", userStatuses.size());
        return userStatuses;
    }

    @Override
    @Transactional
    public UserStatus update(UUID statusId, UserDto.UpdateReq request) {
        UserStatus userStatus = userStatusRepository.findById(statusId)
                .orElseThrow(() -> new UserStatusNotFoundException(Map.of("statusId", statusId)));

        userStatus.update(request.getNewLastActiveAt());
        UserStatus updatedStatus = userStatusRepository.save(userStatus);
        log.debug("유저 상태 업데이트 완료: userStatusId={}", statusId); // 활동할 때마다 호출되므로 INFO로 남기지 않음
        return updatedStatus;
    }

    @Override
    @Transactional
    public UserStatusDto.Response updateByUserId(UUID userId, Instant newLastActiveAt) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(Map.of("userId", userId));
        }

        UserStatus userStatus = userStatusRepository.findByUserId(userId)
                .orElseThrow(() -> new UserStatusNotFoundException(Map.of("userId", userId)));

        userStatus.update(newLastActiveAt);
        UserStatus updatedStatus = userStatusRepository.save(userStatus);
        log.debug("유저 상태 업데이트 완료: userId={}", userId); // 활동할 때마다 호출되므로 INFO로 남기지 않음
        return userStatusMapper.toDto(updatedStatus);
    }

    @Override
    @Transactional
    public void delete(UUID statusId) {
        log.debug("유저 상태 삭제 시작: userStatusId={}", statusId);
        UserStatus userStatus = userStatusRepository.findById(statusId)
                .orElseThrow(() -> new UserStatusNotFoundException(Map.of("statusId", statusId)));
        userStatusRepository.delete(userStatus);
        log.info("유저 상태 삭제 완료: userStatusId={}", statusId);
    }
}
