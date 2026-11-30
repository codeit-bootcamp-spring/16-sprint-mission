package com.sprint.mission.discodeit.dto.user;

import com.sprint.mission.discodeit.dto.binaryContent.BinaryContentDto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record UserDto(
        UUID id,

        @Schema(example = "김코드")
        String username,

        @Schema(example = "kimcode123@codeit.com")
        String email,

        BinaryContentDto profile,

        boolean online
) {
}
