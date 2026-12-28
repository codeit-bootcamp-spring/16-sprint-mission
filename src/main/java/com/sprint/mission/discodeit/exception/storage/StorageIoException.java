package com.sprint.mission.discodeit.exception.storage;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.io.IOException;
import java.util.Map;
import java.util.UUID;

public class StorageIoException extends StorageException {
    public StorageIoException(Map<String, Object> details, Throwable cause) {
        super(ErrorCode.STORAGE_IO_ERROR, details, cause);
    }

    public static StorageIoException of(String operation, UUID binaryContentId, IOException cause) {
        return new StorageIoException(
                Map.of("operation", operation, "binaryContentId", binaryContentId),
                cause
        );
    }

    public static StorageIoException of(String operation, IOException cause) {
        return new StorageIoException(
                Map.of("operation", operation),
                cause
        );
    }
}
