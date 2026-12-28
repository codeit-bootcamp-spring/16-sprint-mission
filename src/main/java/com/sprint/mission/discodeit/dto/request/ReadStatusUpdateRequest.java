package com.sprint.mission.discodeit.dto.request;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record ReadStatusUpdateRequest(
        @NotNull
        Instant newLastReadAt
) {}
