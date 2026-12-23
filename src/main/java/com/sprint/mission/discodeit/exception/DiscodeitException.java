package com.sprint.mission.discodeit.exception;

import lombok.Getter;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

// 모든 도메인 예외가 공유하는 발생 시각, 오류 코드, 상황별 추가 정보
@Getter
public class DiscodeitException extends RuntimeException {
    private final Instant timestamp;
    private final ErrorCode errorCode;
    private final Map<String, Object> details;

    public DiscodeitException(ErrorCode errorCode) {
        this(errorCode, Map.of());
    }

    public DiscodeitException(ErrorCode errorCode, Map<String, Object> details) {
        this(errorCode, details, null);
    }

    public DiscodeitException(ErrorCode errorCode, Map<String, Object> details, Throwable cause) {
        super(Objects.requireNonNull(errorCode).getMessage(), cause);
        this.timestamp = Instant.now();
        this.errorCode = errorCode;
        // 호출자가 원본 Map을 변경해도 예외에 기록된 항목은 유지한다.
        this.details = Map.copyOf(details);
    }
}
