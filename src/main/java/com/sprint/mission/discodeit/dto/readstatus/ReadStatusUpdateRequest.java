package com.sprint.mission.discodeit.dto.readstatus;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.time.Instant;

@Builder
public record ReadStatusUpdateRequest(

        @NotNull
        @Schema(example = "2026-12-01T07:30:00Z")
        Instant newLastReadAt
) {
}
