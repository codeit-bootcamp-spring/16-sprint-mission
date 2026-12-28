package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.dto.ErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(DiscodeitException.class)
    public ResponseEntity<ErrorResponse> handleCustom(DiscodeitException e, HttpServletRequest request) {
        if (e.getErrorCode().getStatus().is5xxServerError()) {
            log.error("서버 예외: method={}, uri={}, code={}, details={}", request.getMethod(),
                    request.getRequestURI(), e.getErrorCode(), e.getDetails(), e);
        } else {
            log.warn("비즈니스 예외: method={}, uri={}, code={}, details={}", request.getMethod(),
                    request.getRequestURI(), e.getErrorCode(), e.getDetails());
        }
        return error(e.getErrorCode(), e.getDetails(), e);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e, HttpServletRequest request) {
        // e.getMessage()에는 거절된 입력값(비밀번호 등)이 들어 있어 필드 이름과 검증 메시지만 남김
        // 한 필드가 여러 검증에 걸리면 메시지를 이어 붙임
        Map<String, Object> details = e.getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage,
                        (first, second) -> first + ", " + second));
        log.warn("잘못된 요청: method={}, uri={}, details={}", request.getMethod(), request.getRequestURI(), details);

        return error(ErrorCode.INVALID_REQUEST, details, e);
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class,
            MissingServletRequestPartException.class
    })
    public ResponseEntity<ErrorResponse> handleBadRequest(
            Exception e, HttpServletRequest request) {

        log.warn("잘못된 요청: method={}, uri={}, type={}",
                request.getMethod(),
                request.getRequestURI(),
                e.getClass().getSimpleName());

        return error(ErrorCode.INVALID_REQUEST, e);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleUniqueConflict(
            DataIntegrityViolationException e, HttpServletRequest request
    ) {
        log.warn("DB 제약 조건 위반: method={}, uri={}", request.getMethod(), request.getRequestURI());
        return error(ErrorCode.DATA_CONFLICT, e);
    }

    @ExceptionHandler({IOException.class, UncheckedIOException.class})
    public ResponseEntity<ErrorResponse> handleFileError(
            Exception e, HttpServletRequest request) {
        log.error("파일 처리 실패: method={}, uri={}", request.getMethod(), request.getRequestURI(), e);
        return error(ErrorCode.FILE_STORAGE_ERROR, e);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleExceptionError(
            Exception e, HttpServletRequest request
    ) {
        log.error("알 수 없는 오류 발생: method={}, uri={}",request.getMethod(), request.getRequestURI(), e);
        return error(ErrorCode.INTERNAL_SERVER_ERROR, e);
    }

    private ResponseEntity<ErrorResponse> error(ErrorCode errorCode, Exception e) {
        return error(errorCode, Map.of(), e);
    }

    private ResponseEntity<ErrorResponse> error(ErrorCode errorCode, Map<String, Object> details, Exception e) {
        return ResponseEntity.status(errorCode.getStatus())
                .body(ErrorResponse.of(errorCode, errorCode.getMessage(), details, e));
    }
}
