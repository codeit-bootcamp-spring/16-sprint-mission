package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;

public class BinaryContentProcessingException extends BinaryContentException {

  public BinaryContentProcessingException(String field, Object value, Throwable cause) {
    super(ErrorCode.BINARY_CONTENT_PROCESSING_FAILED, Map.of(field, value), cause);
  }
}
