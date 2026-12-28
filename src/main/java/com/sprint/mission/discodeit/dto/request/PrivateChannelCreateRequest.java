package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record PrivateChannelCreateRequest(
        @NotEmpty(message = "참여자를 한 명 이상 선택해 주세요.")
        List<@NotNull(message = "참여자 ID는 필수입니다.") UUID> participantIds
) {
}