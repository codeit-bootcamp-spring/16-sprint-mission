package com.sprint.mission.discodeit.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleDiscodeitException(
            DiscodeitException e,
            HttpServletRequest request
    ) {
        ErrorCode errorCode = e.getErrorCode();

        if (errorCode.getStatus().is5xxServerError()) {
            log.error("서버 예외 발생 - method={}, uri={}, code={}, details={}",
                    request.getMethod(), request.getRequestURI(), errorCode, e.getDetails(), e);
        } else {
            log.warn("비즈니스 예외 발생 - method={}, uri={}, code={}, details={}",
                    request.getMethod(), request.getRequestURI(), errorCode, e.getDetails());
        }

        return error(errorCode, e.getDetails(), e);
    }

    @ExceptionHandler({IOException.class, UncheckedIOException.class})
    public ResponseEntity<ErrorResponse> handleIOException(
            Exception e,
            HttpServletRequest request
    ) {
        log.error("파일 처리 실패 - method={}, uri={}",
                request.getMethod(), request.getRequestURI(), e);

        return error(ErrorCode.FILE_STORAGE_ERROR, e);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException e,
            HttpServletRequest request
    ) {
        log.warn("잘못된 요청 - method={}, uri={}",
                request.getMethod(), request.getRequestURI());

        return error(ErrorCode.INVALID_REQUEST, e);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException e,
            HttpServletRequest request
    ) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": "
                        + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        List<String> fields = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getField)
                .distinct()
                .toList();

        log.warn("요청 데이터 검증 실패 - method={}, uri={}, fields={}",
                request.getMethod(), request.getRequestURI(), fields);

        return error(
                ErrorCode.VALIDATION_FAILED,
                Map.of("fields", fields, "reason", message),
                e
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException e,
            HttpServletRequest request
    ) {
        log.warn("파일 업로드 실패 - 최대 파일 크기 초과, method={}, uri={}",
                request.getMethod(), request.getRequestURI());

        return error(ErrorCode.FILE_SIZE_EXCEEDED, e);
    }

    private ResponseEntity<ErrorResponse> error(
            ErrorCode errorCode,
            Exception e
    ) {
        return error(errorCode, Map.of(), e);
    }

    private ResponseEntity<ErrorResponse> error(
            ErrorCode errorCode,
            Map<String, Object> details,
            Exception e
    ) {
        return ResponseEntity.status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode, details, e));
    }
}
