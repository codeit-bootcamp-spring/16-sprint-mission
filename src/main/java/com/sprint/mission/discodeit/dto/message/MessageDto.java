package com.sprint.mission.discodeit.dto.message;

import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.dto.user.UserDto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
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
