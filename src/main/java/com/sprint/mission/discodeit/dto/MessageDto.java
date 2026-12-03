package com.sprint.mission.discodeit.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageDto(
        UUID id,
        Instant createdAt,
        Instant updatedAt,

        @Schema(example = "안녕하세요!")
        String content,

        UUID channelId,

        UserDto author,

        List<BinaryContentDto> attachments
) {
}
