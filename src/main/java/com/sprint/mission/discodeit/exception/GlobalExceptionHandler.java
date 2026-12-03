package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.dto.response.ErrorResponse;
import java.util.NoSuchElementException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleBadRequest(IllegalArgumentException e) {
    return error(ErrorCode.INVALID_REQUEST, e.getMessage());
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatch(
          MethodArgumentTypeMismatchException e
  ) {
    return error(ErrorCode.INVALID_REQUEST,
            "요청 파라미터 형식이 올바르지 않습니다: " + e.getName());
  }

  @ExceptionHandler({
          HttpMessageNotReadableException.class,
          MissingServletRequestParameterException.class,
          MissingServletRequestPartException.class
  })
  public ResponseEntity<ErrorResponse> handleInvalidRequest() {
    return error(ErrorCode.INVALID_REQUEST, null);
  }

  @ExceptionHandler(NoSuchElementException.class)
  public ResponseEntity<ErrorResponse> handleNotFound(NoSuchElementException e) {
    return error(ErrorCode.RESOURCE_NOT_FOUND, e.getMessage());
  }

  @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleUnsupportedMediaType() {
    return error(ErrorCode.UNSUPPORTED_MEDIA_TYPE, null);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpectedError(Exception e) {
    log.error("Unexpected API error", e);
    return error(ErrorCode.INTERNAL_ERROR, null);
  }

  private ResponseEntity<ErrorResponse> error(ErrorCode code, String detail) {
    String message = detail == null || detail.isBlank()
            ? code.getMessage()
            : detail;

    return ResponseEntity.status(code.getStatus())
            .body(new ErrorResponse(code.name(), message));
  }
}