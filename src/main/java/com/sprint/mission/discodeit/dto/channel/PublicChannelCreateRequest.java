package com.sprint.mission.discodeit.dto.channel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record PublicChannelCreateRequest(

        @NotBlank(message = "채널 이름은 필수입니다.")
        @Schema(description = "공개 채널 이름", example = "일반 채널")
        String name,

        @Schema(
                description = "공개 채널 설명",
                example = "자유롭게 대화하는 채널입니다."
        )
        String description
) {
}
