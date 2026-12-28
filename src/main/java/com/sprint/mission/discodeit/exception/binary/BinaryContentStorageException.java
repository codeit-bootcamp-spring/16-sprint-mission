package com.sprint.mission.discodeit.exception.binary;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class BinaryContentStorageException extends DiscodeitException {

  public BinaryContentStorageException(String operation) {
    super(
        ErrorCode.FILE_STORAGE_ERROR,
        Map.of("operation", operation)
    );
  }
}