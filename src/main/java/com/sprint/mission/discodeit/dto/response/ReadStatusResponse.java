package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.entity.ReadStatus;

import java.time.Instant;
import java.util.UUID;

public record ReadStatusResponse(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        UUID userId,
        UUID channelId,
        Instant lastReadAt
) {
    public static ReadStatusResponse from(ReadStatus value) {
        return new ReadStatusResponse(value.getId(), value.getCreatedAt(), value.getUpdatedAt(), value.getUserId(), value.getChannelId(), value.getLastReadAt());
    }
}
