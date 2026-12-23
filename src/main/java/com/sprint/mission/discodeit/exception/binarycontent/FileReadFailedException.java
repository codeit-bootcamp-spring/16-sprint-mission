package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class FileReadFailedException extends BinaryContentException {
    public FileReadFailedException(UUID binaryContentId, Throwable cause) {
        super(ErrorCode.FILE_READ_FAILED, Map.of("binaryContentId", binaryContentId), cause);
    }
}
