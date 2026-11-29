package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record ReadStatusUpdateBody(@NotNull(message = "마지막 읽은 시각은 필수입니다.") Instant newLastReadAt) {
}
