package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import ch.qos.logback.core.spi.ErrorCodes;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  // 직접 만든 예외 전부
  @ExceptionHandler(DiscodeitException.class)
  public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException e) {
    ErrorCode errorCode = e.getErrorCode();
    ErrorResponse response = new ErrorResponse(
            e.getTimestamp(),
            errorCode.name(),
            e.getMessage(),
            e.getDetails(),
            e.getClass().getSimpleName(),
            errorCode.getStatusCode()
    );
    return ResponseEntity.status(errorCode.getStatusCode()).body(response);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException e) {
    Map<String, Object> details = new HashMap<>();
    e.getBindingResult().getFieldErrors()
            .forEach(error -> details.put(error.getField(), error.getDefaultMessage()));

    log.warn("입력값 검증 실패: {}", details);

    ErrorCode errorCode = ErrorCode.INVALID_INPUT;
    ErrorResponse response = new ErrorResponse(
            Instant.now(),
            errorCode.name(),
            errorCode.getMessage(),
            details,
            e.getClass().getSimpleName(),
            errorCode.getStatusCode()
    );
    return ResponseEntity.status(errorCode.getStatusCode()).body(response);
  }


  // 예상하지 못한 나머지
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleException(Exception e) {
    log.error("예상하지 못한 오류 발생", e);
    HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
    ErrorResponse response = new ErrorResponse(
            Instant.now(),
            "INTERNAL_SERVER_ERROR",
            "서버 내부 오류가 발생했습니다.",
            Map.of(),
            e.getClass().getSimpleName(),
            status.value()
    );
    return ResponseEntity.status(status).body(response);
  }

}
