package com.sprint.mission.discodeit.exception;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        String code,
        String message,
        Map<String, Object> detail,
        String exceptionType,
        int status
) {
    public static ErrorResponse from(DiscodeitException ex) {
        ErrorCode code = ex.getErrorCode();
        return new ErrorResponse(
                ex.getTimestamp(),
                code.name(),
                code.getMessage(),
                ex.getDetails(),
                ex.getClass().getSimpleName(),
                code.getStatus().value()
        );
    }

    public static ErrorResponse of(ErrorCode code, Exception ex, Map<String, Object> details) {
        return new ErrorResponse(
                Instant.now(),
                code.name(),
                code.getMessage(),
                details,
                ex.getClass().getSimpleName(),
                code.getStatus().value()
        );
    }
}
