package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record PrivateChannelBody(@NotEmpty(message = "참여자는 한 명 이상 필요합니다.") List<@NotNull(message = "참여자 ID는 null일 수 없습니다.") UUID> participantIds) {
}
