package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.entity.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserStatusResponse(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        UUID userId,
        Instant lastActiveAt,
        boolean online
) {
    public static UserStatusResponse from(UserStatus value) {
        return new UserStatusResponse(value.getId(), value.getCreatedAt(), value.getUpdatedAt(), value.getUserId(), value.getLastActiveAt(), value.isOnline());
    }
}
