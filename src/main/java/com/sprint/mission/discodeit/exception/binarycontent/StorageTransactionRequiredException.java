package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class StorageTransactionRequiredException extends BinaryContentException {
    public StorageTransactionRequiredException() {
        super(ErrorCode.STORAGE_TRANSACTION_REQUIRED, Map.of());
    }
}
