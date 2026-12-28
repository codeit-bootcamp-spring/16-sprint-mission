package com.sprint.mission.discodeit.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(DiscodeitException.class)
  public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException e) {
    HttpStatus status = e.getErrorCode().getStatus();
    if (status.is5xxServerError()) {
      log.error("서버 예외 발생 - code={}, details={}", e.getErrorCode(), e.getDetails(), e);
    } else {
      log.warn("비즈니스 예외 발생 - code={}, details={}", e.getErrorCode(), e.getDetails());
    }
    return ResponseEntity.status(status).body(ErrorResponse.from(e));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleIllegalArgumentException(IllegalArgumentException e) {
    log.warn("잘못된 요청 예외 발생 - message={}", e.getMessage());
    ErrorResponse response = ErrorResponse.of(
            ErrorCode.INVALID_REQUEST,
            e,
            Map.of("에러이유", e.getMessage() == null ? "" : e.getMessage())
    );
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
  }

  @ExceptionHandler(NoSuchElementException.class)
  public ResponseEntity<ErrorResponse> handleNoSuchElementException(NoSuchElementException e) {
    log.warn("대상을 찾을 수 없음 - message={}", e.getMessage());
    ErrorResponse response = ErrorResponse.of(
            ErrorCode.INVALID_REQUEST,
            e,
            Map.of("에러이유", e.getMessage() == null ? "" : e.getMessage())
    );
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleException(Exception e) {
    log.error("처리되지 않은 예외 발생", e);
    ErrorResponse response = ErrorResponse.of(
            ErrorCode.INTERNAL_SERVER_ERROR,
            e,
            Map.of("에러이유", e.getMessage() == null ? "" : e.getMessage())
    );
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(
          MethodArgumentNotValidException e
  ) {
    Map<String, Object> fieldErrors = new LinkedHashMap<>();
    for (FieldError error : e.getBindingResult().getFieldErrors()) {
      fieldErrors.put(error.getField(), error.getDefaultMessage());
    }

    log.warn("요청 유효성 검증 실패 - errors={}", fieldErrors);

    ErrorResponse response = ErrorResponse.of(
            ErrorCode.INVALID_REQUEST,
            e,
            fieldErrors
    );
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
  }

}
