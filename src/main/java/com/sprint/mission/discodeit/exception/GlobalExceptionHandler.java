package com.sprint.mission.discodeit.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessLogicException.class)
    public ResponseEntity<ErrorResponse> handleBusinessLogicException(
            BusinessLogicException e,
            HttpServletRequest request
    ) {
        ExceptionCode exceptionCode = e.getExceptionCode();

        if (exceptionCode.getStatus().is5xxServerError()) {
            log.error("비즈니스 처리 오류 - method={}, uri={}, code={}, details={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    exceptionCode,
                    e.getDetails(), e);
        } else {
            log.warn("비즈니스 예외 발생 - method={}, uri={}, code={}, details={}",
                    request.getMethod(),
                    request.getRequestURI(),
                    exceptionCode,
                    e.getDetails());
        }

        return error(exceptionCode.getStatus(), e.getMessage());
    }

    @ExceptionHandler({IOException.class, UncheckedIOException.class})
    public ResponseEntity<ErrorResponse> handleIOException(
            Exception e,
            HttpServletRequest request
    ) {
        log.error("파일 처리 실패 - method={}, uri={}",
                request.getMethod(),
                request.getRequestURI(), e);

        return error(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "파일 처리 중 오류가 발생했습니다."
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgumentException(
            IllegalArgumentException e,
            HttpServletRequest request
    ) {
        log.warn("잘못된 요청 - method={}, uri={}",
                request.getMethod(),
                request.getRequestURI());

        return error(HttpStatus.BAD_REQUEST, e.getMessage());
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

        log.warn("요청 데이터 검증 실패 - method={}, uri={}, fields={}",
                request.getMethod(),
                request.getRequestURI(),
                e.getBindingResult().getFieldErrors().stream()
                        .map(FieldError::getField)
                        .distinct()
                        .toList());

        return error(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleMaxUploadSizeExceededException(
            MaxUploadSizeExceededException e,
            HttpServletRequest request
    ) {
        log.warn("파일 업로드 실패 - 최대 파일 크기 초과, method={}, uri={}",
                request.getMethod(),
                request.getRequestURI());

        return error(
                HttpStatus.CONTENT_TOO_LARGE,
                "파일 크기가 허용된 최대 크기를 초과했습니다."
        );
    }

    private ResponseEntity<ErrorResponse> error(
            HttpStatus status,
            String message
    ) {
        return ResponseEntity.status(status)
                .body(new ErrorResponse(status.value(), message));
    }
}
