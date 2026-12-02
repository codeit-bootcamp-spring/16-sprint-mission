package com.sprint.mission.discodeit.dto.response;

import org.slf4j.MDC;

import java.time.Instant;
import java.util.UUID;

public record ErrorResponse(String code, String message, String traceId, Instant timestamp) {

    public static ErrorResponse of(String code, String message) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            traceId = UUID.randomUUID().toString();
        }
        return new ErrorResponse(code, message, traceId, Instant.now());
    }
}
