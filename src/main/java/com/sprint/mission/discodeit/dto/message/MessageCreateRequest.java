package com.sprint.mission.discodeit.dto.message;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.UUID;

@Builder
public record MessageCreateRequest(

        @Schema(description = "메시지 내용", example = "안녕하세요!")
        String content,

        @NotNull(message = "채널 ID는 필수입니다.")
        @Schema(description = "채널 ID")
        UUID channelId,

        @NotNull(message = "사용자 ID는 필수입니다.")
        @Schema(description = "메시지 작성자 ID")
        UUID authorId
) {
}
