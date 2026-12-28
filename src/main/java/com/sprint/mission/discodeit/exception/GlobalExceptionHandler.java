package com.sprint.mission.discodeit.exception;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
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
            DiscodeitException e
    ) {
        ErrorCode errorCode = e.getErrorCode();

        if (errorCode.getStatus().is5xxServerError()) {
            log.error("서버 예외 발생 - code={}, details={}",
                    errorCode, e.getDetails(), e);
        } else {
            log.warn("비즈니스 예외 발생 - code={}, details={}",
                    errorCode, e.getDetails());
        }

        return error(errorCode, e.getDetails(), e);
    }

    @ExceptionHandler({IOException.class, UncheckedIOException.class})
    public ResponseEntity<ErrorResponse> handleIOException(
            Exception e
    ) {
        log.error("파일 처리 실패", e);

        return error(ErrorCode.FILE_STORAGE_ERROR, e);
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception e) {
        log.warn("잘못된 요청 형식 - type={}", e.getClass().getSimpleName());
        return error(ErrorCode.INVALID_REQUEST, e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception e) {
        if (e instanceof org.springframework.web.ErrorResponse response
                && response.getStatusCode().is4xxClientError()) {
            log.warn("요청 처리 실패 - type={}", e.getClass().getSimpleName());
            return ResponseEntity.status(response.getStatusCode())
                    .headers(response.getHeaders())
                    .body(new ErrorResponse(java.time.Instant.now(), ErrorCode.INVALID_REQUEST.name(),
                            ErrorCode.INVALID_REQUEST.getMessage(), Map.of(), e.getClass().getSimpleName(),
                            response.getStatusCode().value()));
        }
        log.error("서버 내부 오류 발생", e);
        return error(ErrorCode.INTERNAL_SERVER_ERROR, e);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException e
    ) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": "
                        + error.getDefaultMessage())
                .collect(Collectors.joining(", "));

        List<String> fields = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getField)
                .distinct()
                .toList();

        log.warn("요청 데이터 검증 실패 - fields={}", fields);

        return error(
                ErrorCode.VALIDATION_FAILED,
                Map.of("fields", fields, "reason", message),
                e
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException e
    ) {
        log.warn("파일 업로드 실패 - 최대 파일 크기 초과");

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
