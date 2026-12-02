package com.sprint.mission.discodeit.dto.response.user;

import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;

import java.time.Instant;
import java.util.UUID;

public record UserDto(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        String username,
        String email,
        BinaryContentDto profile,
        Boolean online
) {
}