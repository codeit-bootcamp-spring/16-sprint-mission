package com.sprint.mission.discodeit.exception.storage;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;
import java.util.UUID;

public class StorageFileNotFoundException extends StorageException {
    public StorageFileNotFoundException(Map<String, Object> details) {
        super(ErrorCode.STORAGE_FILE_NOT_FOUND, details);
    }

    public static StorageFileNotFoundException withId(UUID binaryContentId) {
        return new StorageFileNotFoundException(Map.of("binaryContentId", binaryContentId));
    }
}
