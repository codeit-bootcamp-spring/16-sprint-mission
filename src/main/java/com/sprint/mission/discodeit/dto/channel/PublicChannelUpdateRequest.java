package com.sprint.mission.discodeit.dto.channel;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Builder
public record PublicChannelUpdateRequest(

        @Schema(example = "변경된 채널 이름")
        String newName,

        @Schema(example = "변경된 채널 설명입니다.")
        String newDescription
) {
}
