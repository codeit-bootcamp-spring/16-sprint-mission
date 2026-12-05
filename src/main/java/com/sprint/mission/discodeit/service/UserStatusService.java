package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserStatusDto;

import java.time.Instant;
import java.util.UUID;

public interface UserStatusService {

    // 특정 유저의 유저 상태 수정
    UserStatusDto updateByUserId(UUID userId, Instant lastActiveAt);
}
