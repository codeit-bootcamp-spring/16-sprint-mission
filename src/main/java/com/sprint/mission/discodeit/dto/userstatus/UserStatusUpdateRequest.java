package com.sprint.mission.discodeit.dto.userstatus;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.Builder;

import java.time.Instant;

@Builder
public record UserStatusUpdateRequest(

        @Schema(example = "2026-12-01T07:30:00Z")
        @NotNull(message = "마지막 활동 시간은 필수입니다.")
        @PastOrPresent(message = "마지막 활동 시간은 미래일 수 없습니다.")
        Instant newLastActiveAt
) {
}
