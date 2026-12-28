package com.sprint.mission.discodeit.dto.channel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record PublicChannelUpdateRequest(

        @Schema(
                description = "변경할 공개 채널 이름",
                example = "변경된 채널 이름"
        )
        @Size(max = 100, message = "채널 이름은 100자 이하여야 합니다.")
        @Pattern(regexp = "(?sU).*\\S.*", message = "채널 이름은 비어 있을 수 없습니다.")
        String newName,

        @Schema(
                description = "변경할 공개 채널 설명",
                example = "변경된 채널 설명입니다."
        )
        @Size(max = 500, message = "채널 설명은 500자 이하여야 합니다.")
        String newDescription
) {
}
