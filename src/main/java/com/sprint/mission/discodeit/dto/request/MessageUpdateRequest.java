package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.Size;

public record MessageUpdateRequest(
    @Size(max = 2000, message = "메시지는 2000자 이하여야 합니다.")
    String newContent
) {

}
