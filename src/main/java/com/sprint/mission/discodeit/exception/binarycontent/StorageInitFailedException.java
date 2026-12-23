package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class StorageInitFailedException extends BinaryContentException {
    public StorageInitFailedException(Throwable cause) {
        super(ErrorCode.STORAGE_INIT_FAILED, Map.of(), cause);
    }
}
