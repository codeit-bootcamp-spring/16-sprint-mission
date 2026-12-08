package com.sprint.mission.discodeit.dto.response;

public record ErrorResponse(
        String code,
        String message
) {
}