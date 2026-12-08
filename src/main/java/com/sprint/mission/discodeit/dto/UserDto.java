package com.sprint.mission.discodeit.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record UserDto(
        UUID id,
        String username,
        String email,
        BinaryContentDto profile,
        Boolean online,
        Instant createdAt,
        Instant updatedAt
) {
    @JsonProperty("profileId")
    public UUID profileId() {
        return profile == null ? null : profile.id();
    }
}
