package com.sprint.mission.discodeit.dto.request;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record ReadStatusCreateRequest(
        @NotNull
        UUID userId,
        @NotNull
        UUID channelId,
        @NotNull
        Instant lastReadAt
) {

}
