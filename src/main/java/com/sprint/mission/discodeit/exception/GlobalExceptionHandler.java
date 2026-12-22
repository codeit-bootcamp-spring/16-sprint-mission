package com.sprint.mission.discodeit.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RequiredArgsConstructor
@RestControllerAdvice
public class GlobalExceptionHandler {

  private final ErrorCodeStatusMapper errorCodeStatusMapper;

  // 1. 직접 정의한 예외
  @ExceptionHandler(DiscodeitException.class)
  public ResponseEntity<ErrorResponse> handleDiscodeitException(DiscodeitException e) {
    HttpStatus status = errorCodeStatusMapper.toStatus(e.getErrorCode());
    if (status.is5xxServerError()) {
      log.error("서버 예외 발생: code={}, details={}", e.getErrorCode(), e.getDetails(), e);
    } else {
      log.warn("비즈니스 예외 발생: code={}, details={}", e.getErrorCode(), e.getDetails());
    }
    return ResponseEntity
            .status(status)
            .body(ErrorResponse.of(e, status.value()));
  }

  // 2. @Valid 검증 실패: details에 "필드명 -> 오류 메시지"를 담는다
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationException(
          MethodArgumentNotValidException e) {
    Map<String, Object> details = new LinkedHashMap<>();
    for (ObjectError error : e.getBindingResult().getAllErrors()) {
      String key = error instanceof FieldError fieldError
              ? fieldError.getField() : error.getObjectName();
      details.merge(key, String.valueOf(error.getDefaultMessage()),
              (previous, current) -> previous + ", " + current);
    }
    log.warn("요청 유효성 검증 실패: details={}", details);
    return toResponse(e, ErrorCode.VALIDATION_FAILED, details);
  }

  // 3. JSON 형식 오류
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleNotReadableException(
          HttpMessageNotReadableException e) {
    log.warn("요청 본문을 읽을 수 없음: {}", e.getMessage());
    return toResponse(e, ErrorCode.INVALID_REQUEST,
            Map.of("reason", "요청 본문의 형식이 올바르지 않습니다."));
  }

  // 4. 파라미터 타입 오류 (예: UUID 자리에 일반 문자열)
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatchException(
          MethodArgumentTypeMismatchException e) {
    log.warn("요청 파라미터 타입 불일치: name={}, value={}", e.getName(), e.getValue());
    return toResponse(e, ErrorCode.INVALID_REQUEST,
            Map.of(e.getName(), "값의 형식이 올바르지 않습니다."));
  }

  // 5. 나머지 전부
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleException(Exception e) {
    // 없는 경로, 필수 파라미터 누락 등 Spring MVC 예외는 원래 상태 코드를 유지한다.
    if (e instanceof org.springframework.web.ErrorResponse springError
            && springError.getStatusCode().is4xxClientError()) {
      int status = springError.getStatusCode().value();
      String reason = springError.getBody().getDetail();
      log.warn("잘못된 요청: status={}, reason={}", status, reason);
      Map<String, Object> details = reason == null ? Map.of() : Map.of("reason", reason);
      return ResponseEntity
              .status(status)
              .body(ErrorResponse.of(e, ErrorCode.INVALID_REQUEST, details, status));
    }

    // 내부 정보가 노출되지 않도록 원본 메시지는 로그에만 남긴다.
    log.error("처리되지 않은 예외 발생", e);
    return toResponse(e, ErrorCode.INTERNAL_SERVER_ERROR, Map.of());
  }

  private ResponseEntity<ErrorResponse> toResponse(Exception e, ErrorCode errorCode,
                                                   Map<String, Object> details) {
    HttpStatus status = errorCodeStatusMapper.toStatus(errorCode);
    return ResponseEntity
            .status(status)
            .body(ErrorResponse.of(e, errorCode, details, status.value()));
  }
}