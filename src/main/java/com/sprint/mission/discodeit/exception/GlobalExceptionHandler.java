package com.sprint.mission.discodeit.exception;

import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleDiscodeit(
        DiscodeitException exception
    ) {
        log.warn(
            "비즈니스 예외: code={}, details={}",
            exception.getErrorCode(),
            exception.getDetails()
        );

        return buildResponse(
            exception.getErrorCode().getStatus(),
            exception.getErrorCode().name(),
            exception.getMessage(),
            exception.getDetails(),
            exception
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
        MethodArgumentNotValidException exception
    ) {
        Map<String, Object> details = new LinkedHashMap<>();

        exception.getBindingResult()
            .getFieldErrors()
            .forEach(error -> details.put(
                error.getField(),
                error.getDefaultMessage()
            ));

        return buildResponse(
            HttpStatus.BAD_REQUEST,
            ErrorCode.VALIDATION_FAILED.name(),
            ErrorCode.VALIDATION_FAILED.getMessage(),
            details,
            exception
        );
    }

    @ExceptionHandler({
        HandlerMethodValidationException.class,
        ConstraintViolationException.class
    })
    public ResponseEntity<ErrorResponse> handleConstraint(
        Exception exception
    ) {
        return buildResponse(
            HttpStatus.BAD_REQUEST,
            ErrorCode.VALIDATION_FAILED.name(),
            ErrorCode.VALIDATION_FAILED.getMessage(),
            Map.of("reason", exception.getMessage()),
            exception
        );
    }

    @ExceptionHandler({
        MissingServletRequestParameterException.class,
        MethodArgumentTypeMismatchException.class,
        HttpMessageNotReadableException.class
    })
    public ResponseEntity<ErrorResponse> handleInvalidParameter(
        Exception exception
    ) {
        return buildResponse(
            HttpStatus.BAD_REQUEST,
            ErrorCode.INVALID_REQUEST.name(),
            ErrorCode.INVALID_REQUEST.getMessage(),
            Map.of("reason", exception.getMessage()),
            exception
        );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleLegacyNotFound(
        ResourceNotFoundException exception
    ) {
        return buildResponse(
            HttpStatus.NOT_FOUND,
            "RESOURCE_NOT_FOUND",
            exception.getMessage(),
            Map.of(),
            exception
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
        IllegalArgumentException exception
    ) {
        return buildResponse(
            HttpStatus.BAD_REQUEST,
            ErrorCode.INVALID_REQUEST.name(),
            exception.getMessage(),
            Map.of(),
            exception
        );
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(
        IllegalStateException exception
    ) {
        return buildResponse(
            HttpStatus.CONFLICT,
            "CONFLICT",
            exception.getMessage(),
            Map.of(),
            exception
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataConflict(
        DataIntegrityViolationException exception
    ) {
        log.warn("데이터 무결성 위반", exception);

        return buildResponse(
            HttpStatus.CONFLICT,
            "DATA_INTEGRITY_VIOLATION",
            "중복 데이터 또는 참조 무결성 위반입니다.",
            Map.of(),
            exception
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(
        Exception exception
    ) {
        log.error("예상하지 못한 서버 오류", exception);

        return buildResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            ErrorCode.INTERNAL_SERVER_ERROR.name(),
            ErrorCode.INTERNAL_SERVER_ERROR.getMessage(),
            Map.of(),
            exception
        );
    }

    private ResponseEntity<ErrorResponse> buildResponse(
        HttpStatus status,
        String code,
        String message,
        Map<String, Object> details,
        Exception exception
    ) {
        return ResponseEntity.status(status).body(
            new ErrorResponse(
                Instant.now(),
                code,
                message,
                details,
                exception.getClass().getSimpleName(),
                status.value()
            )
        );
    }
}