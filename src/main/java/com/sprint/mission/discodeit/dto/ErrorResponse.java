package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.exception.ErrorCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@Schema(description = "오류 응답")
public record ErrorResponse(
        @Schema(description = "오류 발생 시각", example = "2026-11-13T00:00:00Z")
        Instant timestamp,
        @Schema(description = "오류 코드", example = "USER_NOT_FOUND")
        String code,
        @Schema(description = "오류 메시지", example = "유저를 찾을 수 없습니다.")
        String message,
        @Schema(description = "오류 발생 상황에 대한 추가 정보")
        Map<String, Object> details,
        @Schema(description = "발생한 예외의 클래스 이름", example = "UserNotFoundException")
        String exceptionType,
        @Schema(description = "HTTP 상태 코드", example = "404")
        int status
) {
    public static ErrorResponse of(ErrorCode errorCode, String message, Map<String, Object> details, Exception e) {
        return new ErrorResponse(Instant.now(), errorCode.name(), message, details,
                e.getClass().getSimpleName(), errorCode.getStatus().value());
    }
}
