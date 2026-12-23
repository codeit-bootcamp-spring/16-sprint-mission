package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class StorageSynchronizationRequiredException extends BinaryContentException {
    public StorageSynchronizationRequiredException() {
        super(ErrorCode.STORAGE_SYNCHRONIZATION_REQUIRED, Map.of());
    }
}
