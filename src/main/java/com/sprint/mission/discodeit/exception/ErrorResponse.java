package com.sprint.mission.discodeit.exception;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        String code,
        String message,
        Map<String, Object> details,
        String exceptionType, // 발생한 예외의 클래스 이름
        int status // HTTP 상태코드
) {

    public static ErrorResponse of(DiscodeitException e, int status) {
        return new ErrorResponse(
                e.getTimestamp(),
                e.getErrorCode().name(),
                e.getErrorCode().getMessage(),
                e.getDetails(),
                e.getClass().getSimpleName(),
                status
        );
    }

    public static ErrorResponse of(Exception e, ErrorCode errorCode, Map<String, Object> details,
                                   int status) {
        return new ErrorResponse(
                Instant.now(),
                errorCode.name(),
                errorCode.getMessage(),
                details,
                e.getClass().getSimpleName(),
                status
        );
    }
}