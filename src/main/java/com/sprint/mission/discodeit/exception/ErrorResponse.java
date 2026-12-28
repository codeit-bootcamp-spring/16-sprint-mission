package com.sprint.mission.discodeit.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.validation.BindException;

@Schema(description = "에러 응답 DTO")
@Getter
@AllArgsConstructor
public class ErrorResponse {
    @Schema(description = "에러 발생 시각", example = "2026-12-22T07:28:59.715219300Z")
    private Instant timestamp;

    @Schema(description = "에러 코드", example = "ERROR_CODE")
    private String code;

    @Schema(description = "에러 메세지", example = "Error message")
    private String message;

    @Schema(description = "상세 에러 내용", example = "\"username\": \"김코드\"")
    private Map<String, Object> details;

    @Schema(description = "예외 타입", example = "UserNotFoundException")
    private String exceptionType;

    @Schema(description = "HTTP 상태 코드", example = "404")
    private int status;

    public static ErrorResponse of(DiscodeitException e) {
        ErrorCode errorCode = e.getErrorCode();

        return new ErrorResponse(
                e.getTimestamp(),
                errorCode.name(),
                errorCode.getMessage(),
                e.getDetails(),
                e.getClass().getSimpleName(),
                errorCode.getStatus().value()
        );
    }

    public static ErrorResponse of(ErrorCode errorCode, BindException e) {
        Map<String, Object> details = new LinkedHashMap<>();
        e.getFieldErrors().forEach(err ->
                details.put(err.getField(), err.getDefaultMessage() != null ? err.getDefaultMessage() : "유효하지 않은 값입니다.")
        );

        return new ErrorResponse(
                Instant.now(),
                errorCode.name(),
                errorCode.getMessage(),
                details,
                e.getClass().getSimpleName(),
                errorCode.getStatus().value()
        );
    }

    public static ErrorResponse of(ErrorCode errorCode, Throwable t, Map<String, Object> details) {
        return new ErrorResponse(
                Instant.now(),
                errorCode.name(),
                errorCode.getMessage(),
                details,
                t.getClass().getSimpleName(),
                errorCode.getStatus().value()
        );
    }

    public static ErrorResponse of(ErrorCode errorCode, Exception e, Map<String, Object> details) {
        return new ErrorResponse(
                Instant.now(),
                errorCode.name(),
                errorCode.getMessage(),
                details,
                e.getClass().getSimpleName(),
                errorCode.getStatus().value()
        );
    }

    public static ErrorResponse of(ErrorCode errorCode, Exception e) {
        return of(errorCode, e, Collections.emptyMap());
    }

    public static ErrorResponse of(ErrorCode errorCode, Throwable t) {
        return of(errorCode, t, Collections.emptyMap());
    }
}
