package com.sprint.mission.discodeit.dto.user;

import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.UUID;

@Builder
public record UserDto(

        UUID id,

        @Schema(example = "user1234")
        String username,

        @Schema(example = "user1234@example.com")
        String email,

        BinaryContentDto profile,
        Boolean online
) {
}
