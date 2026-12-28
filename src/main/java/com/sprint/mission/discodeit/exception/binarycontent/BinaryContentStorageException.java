package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class BinaryContentStorageException extends BinaryContentException {

    public BinaryContentStorageException(Map<String, Object> details, Throwable cause) {
        super(ErrorCode.FILE_STORAGE_ERROR, details);
        initCause(cause);
    }
}
