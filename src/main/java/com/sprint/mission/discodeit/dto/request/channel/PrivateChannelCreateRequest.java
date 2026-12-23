package com.sprint.mission.discodeit.dto.request.channel;

import jakarta.validation.constraints.NotEmpty; // null 및 빈 리스트 방지
import jakarta.validation.constraints.NotNull; // null 값 방지

import java.util.List;
import java.util.UUID;

public record PrivateChannelCreateRequest(

        @NotEmpty(message = "참여자 ID가 필요합니다.")
        List<@NotNull(message = "참여자 ID는 null일 수 없습니다.") UUID> participantIds
) {
}
