package com.sprint.mission.discodeit.dto.response;

import org.slf4j.MDC;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ErrorResponse(
        Instant timestamp,
        String code,
        String message,
        Map<String, Object> details,
        String exceptionType,
        int status,
        String traceId
) {

    public static ErrorResponse of(
            String code, String message, Map<String, Object> details, String exceptionType, int status
    ) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
        }
        return new ErrorResponse(Instant.now(), code, message, details, exceptionType, status, traceId);
    }
}
