package com.sprint.mission.discodeit.dto.channel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

import java.util.List;
import java.util.UUID;

@Builder
public record PrivateChannelCreateRequest(

        @Schema(description = "비공개 채널 참여자 ID 목록")
        @NotEmpty(message = "참여자는 최소 한 명 이상이어야 합니다.")
        List<@NotNull(message = "참여자 ID는 필수입니다.") UUID> participantIds
) {
}
