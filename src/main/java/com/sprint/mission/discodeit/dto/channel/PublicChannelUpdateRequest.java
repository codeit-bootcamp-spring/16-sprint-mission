package com.sprint.mission.discodeit.dto.channel;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Builder
public record PublicChannelUpdateRequest(

        @Schema(
                description = "변경할 공개 채널 이름",
                example = "변경된 채널 이름"
        )
        String newName,

        @Schema(
                description = "변경할 공개 채널 설명",
                example = "변경된 채널 설명입니다."
        )
        String newDescription
) {
}
