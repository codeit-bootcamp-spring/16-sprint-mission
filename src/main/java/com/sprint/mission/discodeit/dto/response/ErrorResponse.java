package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        Instant timestamp,
        String code,
        String message,
        Map<String, Object> details,
        String exceptionType,
        int status
) {
    // 도메인 예외는 발생 시각과 당시 기록한 식별자를 그대로 사용한다.
    public static ErrorResponse from(DiscodeitException exception, int status) {
        return new ErrorResponse(exception.getTimestamp(), exception.getErrorCode().name(),
                exception.getMessage(), exception.getDetails(), exception.getClass().getSimpleName(), status);
    }

    // 프레임워크 예외에서는 원본 요청 값이나 내부 예외 메시지를 노출하지 않는다.
    public static ErrorResponse of(Exception exception, ErrorCode code, String message, int status) {
        return new ErrorResponse(Instant.now(), code.name(), message, Map.of(),
                exception.getClass().getSimpleName(), status);
    }

    // 검증 실패는 공통 안내 문구와 입력 필드별 상세 메시지를 분리한다.
    public static ErrorResponse validation(Exception exception, Map<String, Object> details) {
        ErrorCode code = ErrorCode.INVALID_REQUEST;
        return new ErrorResponse(Instant.now(), code.name(), code.getMessage(), Map.copyOf(details),
                exception.getClass().getSimpleName(), 400);
    }
}
