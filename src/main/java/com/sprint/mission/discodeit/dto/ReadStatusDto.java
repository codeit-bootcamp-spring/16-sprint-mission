package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.entity.ReadStatus;

import java.time.Instant;
import java.util.UUID;

public record ReadStatusDto(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        UUID userId,
        UUID channelId,
        Instant lastReadAt
) {
    public static ReadStatusDto from(ReadStatus value) {
        return new ReadStatusDto(value.getId(), value.getCreatedAt(), value.getUpdatedAt(), value.getUserId(), value.getChannelId(), value.getLastReadAt());
    }
}
