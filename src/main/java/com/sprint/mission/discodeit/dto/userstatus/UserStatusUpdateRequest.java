package com.sprint.mission.discodeit.dto.userstatus;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.time.Instant;

@Builder
public record UserStatusUpdateRequest(

        @NotNull
        @Schema(example = "2026-12-01T07:30:00Z")
        Instant newLastActiveAt
) {
}
