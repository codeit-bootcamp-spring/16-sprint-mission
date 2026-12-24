package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.userstatus.UserStatusNotFoundException;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.mapper.UserStatusMapper;
import com.sprint.mission.discodeit.repository.UserStatusRepository;
import com.sprint.mission.discodeit.service.UserStatusService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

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

        // 1. 요청의 ID는 User의 기본 키이므로 UserStatus의 연관 사용자 ID로 조회한다.
        // 조회 결과가 없으면 해당 userId를 예외의 details에 남긴다.
        UserStatus userStatus = userStatusRepository.findByUser_Id(userId)
                .orElseThrow(() ->
                        new UserStatusNotFoundException(userId));

        // 2. 요청에서 전달한 마지막 활동 시각을 저장한다.
        // 온라인 여부는 UserStatus.isOnline()이 이 시각과 현재 시각을 기준으로 판단한다.
        userStatus.updateLastActiveAt(lastActiveAt);

        // 3. 변경된 엔티티에서 바로 DTO를 만든다. DB 반영은 JPA의 변경 감지에 맡긴다.
        return userStatusMapper.toDto(userStatus);
    }
}
