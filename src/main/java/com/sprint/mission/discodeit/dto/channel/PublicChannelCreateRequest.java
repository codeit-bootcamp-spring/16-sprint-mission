package com.sprint.mission.discodeit.dto.channel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record PublicChannelCreateRequest(

        @Schema(example = "일반 채널")
        @NotBlank(message = "채널 이름은 필수입니다.")
        String name,

        @Schema(example = "자유롭게 대화하는 채널입니다.")
        String description
) {
}
