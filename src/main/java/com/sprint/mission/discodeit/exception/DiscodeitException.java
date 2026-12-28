package com.sprint.mission.discodeit.exception;

import java.util.Map;
import java.util.Objects;

public class DiscodeitException extends RuntimeException {

  private final ErrorCode errorCode;
  private final Map<String, Object> details;

  public DiscodeitException(ErrorCode errorCode) {
    this(errorCode, Map.of());
  }

  public DiscodeitException(
      ErrorCode errorCode,
      Map<String, Object> details
  ) {
    super(Objects.requireNonNull(errorCode).getMessage());
    this.errorCode = errorCode;
    this.details = details == null
        ? Map.of()
        : Map.copyOf(details);
  }

  public ErrorCode getErrorCode() {
    return errorCode;
  }

  public Map<String, Object> getDetails() {
    return details;
  }
}