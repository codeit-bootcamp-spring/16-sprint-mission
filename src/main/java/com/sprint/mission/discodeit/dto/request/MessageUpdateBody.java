package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotNull;

public record MessageUpdateBody(@NotNull(message = "수정할 메시지 내용은 필수입니다.") String newContent) {
}
