package com.sprint.mission.discodeit.dto.request.readstatus;

import java.time.Instant;
import java.util.UUID;

import jakarta.validation.constraints.NotNull; // null 값 방지

public record ReadStatusCreateRequest(

        @NotNull(message = "사용자 ID는 필수입니다.")
        UUID userId,

        @NotNull(message = "채널 ID는 필수입니다.")
        UUID channelId,

        // 사용자가 마지막으로 메시지를 읽은 시각
        // 생략한 경우 Service에서 현재 시각으로 설정한다.
        Instant lastReadAt
) {
}
