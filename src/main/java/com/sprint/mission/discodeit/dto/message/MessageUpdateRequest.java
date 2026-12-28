package com.sprint.mission.discodeit.dto.message;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record MessageUpdateRequest(

        @NotBlank(message = "메시지 내용은 필수입니다.")
        @Schema(
                description = "변경할 메시지 내용",
                example = "수정된 메시지입니다."
        )
        String newContent
) {
}
