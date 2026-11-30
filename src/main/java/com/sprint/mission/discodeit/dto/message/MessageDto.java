package com.sprint.mission.discodeit.dto.message;

import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.binaryContent.BinaryContentDto;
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
