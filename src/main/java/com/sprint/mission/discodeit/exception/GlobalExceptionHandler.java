package com.sprint.mission.discodeit.exception;

import java.util.Map;
import java.util.NoSuchElementException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler {

  private final ErrorCodeStatusMapper errorCodeStatusMapper;

  // 1. 우리가 만든 예외
  @ExceptionHandler(DiscodeitException.class)
  public ResponseEntity<ErrorResponse> handleException(DiscodeitException e) {
    HttpStatus status = errorCodeStatusMapper.toStatus(e.getErrorCode());

    if (status.is5xxServerError()) {
      log.error("서버 오류: code={}, details={}", e.getErrorCode(), e.getDetails(), e);
    } else {
      log.warn("요청 처리 실패: code={}, details={}", e.getErrorCode(), e.getDetails());
    }

    return ResponseEntity
        .status(status)
        .body(ErrorResponse.of(e, status.value()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<String> handleException(IllegalArgumentException e) {
    e.printStackTrace();
    return ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(e.getMessage());
  }

  @ExceptionHandler(NoSuchElementException.class)
  public ResponseEntity<String> handleException(NoSuchElementException e) {
    e.printStackTrace();
    return ResponseEntity
        .status(HttpStatus.NOT_FOUND)
        .body(e.getMessage());
  }

  // 2. 예상하지 못한 나머지 예외
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleException(Exception e) {
    log.error("예상하지 못한 오류 발생", e);

    HttpStatus status = errorCodeStatusMapper.toStatus(ErrorCode.INTERNAL_SERVER_ERROR);
    return ResponseEntity
        .status(status)
        .body(ErrorResponse.of(e, ErrorCode.INTERNAL_SERVER_ERROR, Map.of(), status.value()));
  }
}
