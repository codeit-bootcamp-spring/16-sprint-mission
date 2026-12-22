package com.sprint.mission.discodeit.dto.request;

import java.time.Instant;
import jakarta.validation.constraints.NotNull;

public record ReadStatusUpdateRequest(
        @NotNull(message = "마지막으로 읽은 시각은 필수입니다.")
        Instant newLastReadAt
) {

}
