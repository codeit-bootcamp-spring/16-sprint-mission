package com.sprint.mission.discodeit.dto.userstatus;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder
public record UserStatusDto(
        UUID id,
        UUID userId,
        Instant lastActiveAt
) {
}
