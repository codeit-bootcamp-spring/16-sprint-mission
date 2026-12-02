package com.sprint.mission.discodeit.dto;

import jakarta.validation.constraints.NotBlank;

public record PublicChannelCreateRequest(
        @NotBlank(message = "채널 이름은 필수입니다.") String name,
        String description
) {
}
