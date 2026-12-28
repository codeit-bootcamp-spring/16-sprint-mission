package com.sprint.mission.discodeit.exception.storage;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;
import java.util.UUID;

public class StorageFileAlreadyExistsException extends StorageException {
    public StorageFileAlreadyExistsException(Map<String, Object> details) {
        super(ErrorCode.STORAGE_FILE_ALREADY_EXISTS, details);
    }

    public static StorageFileAlreadyExistsException withId(UUID binaryContentId) {
        return new StorageFileAlreadyExistsException(Map.of("binaryContentId", binaryContentId));
    }
}
