package com.sprint.mission.discodeit.exception;

import java.util.Map;

public final class StorageProcessingException extends DiscodeitException {

    public StorageProcessingException(String message, Throwable cause) {
        super(ErrorCode.STORAGE_PROCESSING_FAILED, message, Map.of(), cause);
    }
}
