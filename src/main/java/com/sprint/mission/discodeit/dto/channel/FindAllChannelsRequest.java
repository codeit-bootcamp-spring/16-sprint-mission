package com.sprint.mission.discodeit.dto.channel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record FindAllChannelsRequest(
        @NotNull
        @Schema(description = "조회를 요청하는 사용자 ID")
        UUID userId,

        @Schema(description = "페이징 커서 정보")
        Instant cursor
) {
}
