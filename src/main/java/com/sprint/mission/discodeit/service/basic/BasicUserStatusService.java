package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.UserStatusService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicUserStatusService implements UserStatusService {

    // 사용자 상태 데이터를 관리하는 Repository
    private final UserStatusRepository userStatusRepository;

    // 사용자 상태의 DTO 변환을 담당하는 Mapper
    private final UserStatusMapper userStatusMapper;

    // 사용자 상태 수정 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public UserStatusDto updateByUserId(UUID userId, Instant lastActiveAt) {

        // 1. 사용자 ID를 기준으로 사용자 상태를 조회한다.
        UserStatus userStatus = userStatusRepository.findByUser_Id(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("유저 상태를 찾을 수 없습니다."));

        // 2. 영속 상태의 사용자 상태 객체에서 마지막 접속 시각을 변경한다.
        userStatus.updateLastActiveAt(lastActiveAt);

        // 3. 영속 상태의 엔티티이므로 별도의 save()를 호출하지 않는다.
        // 변경 감지를 통해 수정 사항이 데이터베이스에 반영된다.

        // 4. Mapper를 통해 사용자 상태 정보를 DTO로 변환하여 반환한다.
        return userStatusMapper.toDto(userStatus);
    }
}