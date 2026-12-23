package com.sprint.mission.discodeit.exception;

import lombok.Getter;

import java.util.Map;

@Getter
public class BusinessLogicException extends RuntimeException {

    private final ExceptionCode exceptionCode;
    private final Map<String, Object> details;

    public BusinessLogicException(ExceptionCode exceptionCode) {
        super(exceptionCode.getMessage());
        this.exceptionCode = exceptionCode;
        this.details = Map.of();
    }

    public BusinessLogicException(ExceptionCode exceptionCode, Object... args) {
        this(exceptionCode, Map.of(), args);
    }

    public BusinessLogicException(
            ExceptionCode exceptionCode,
            Map<String, Object> details,
            Object... args
    ) {
        super(String.format(exceptionCode.getMessage(), args));
        this.exceptionCode = exceptionCode;
        this.details = Map.copyOf(details);
    }
}