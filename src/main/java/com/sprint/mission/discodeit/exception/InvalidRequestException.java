package com.sprint.mission.discodeit.exception;

import java.util.Map;

public class InvalidRequestException extends DiscodeitException {

  public InvalidRequestException(String field, Object value) {
    super(
        ErrorCode.INVALID_REQUEST,
        Map.of(
            "field", field,
            "value", String.valueOf(value)
        )
    );
  }
}