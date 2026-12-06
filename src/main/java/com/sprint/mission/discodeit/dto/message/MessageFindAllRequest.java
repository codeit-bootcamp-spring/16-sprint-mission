package com.sprint.mission.discodeit.dto.message;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record MessageFindAllRequest(
        @NotNull
        @Schema(description = "조회할 채널 ID")
        UUID channelId,

        @Schema(description = "페이징 커서 정보")
        Instant cursor
) {
}
