package com.sprint.mission.discodeit.dto.message;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import jakarta.validation.constraints.Size;
import java.util.UUID;

public record MessageCreateRequest(
        @NotNull
        UUID authorId,

        @Schema(example = "안녕하세요!")
        @Size(max = 1000, message = "메시지 내용은 최대 1000자까지 입력할 수 있습니다.")
        String content,

        @NotNull
        UUID channelId
) {
}
