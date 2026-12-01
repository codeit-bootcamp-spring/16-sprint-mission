package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.entity.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserStatusDto(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        UUID userId,
        Instant lastActiveAt,
        boolean online
) {
    public static UserStatusDto from(UserStatus value) {
        return new UserStatusDto(value.getId(), value.getCreatedAt(), value.getUpdatedAt(), value.getUserId(), value.getLastActiveAt(), value.isOnline());
    }
}
