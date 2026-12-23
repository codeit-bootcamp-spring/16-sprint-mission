package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class StoredFileNotFoundException extends BinaryContentException {
    public StoredFileNotFoundException(UUID binaryContentId) {
        super(ErrorCode.STORED_FILE_NOT_FOUND, Map.of("binaryContentId", binaryContentId));
    }
}
