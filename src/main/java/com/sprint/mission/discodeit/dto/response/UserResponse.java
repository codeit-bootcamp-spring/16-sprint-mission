package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        String username,
        String email,
        UUID profileId,
        BinaryContentDto profile,
        Boolean online
) {
    public UserResponse(UserDto user) {
        this(user.id(), user.createdAt(), user.updatedAt(), user.username(), user.email(), user.profileId(),
                user.profile(), user.online());
    }
}
