package com.sprint.mission.discodeit.dto.data;

public record ErrorResponseDto(
        int status,
        String message
) {
}
