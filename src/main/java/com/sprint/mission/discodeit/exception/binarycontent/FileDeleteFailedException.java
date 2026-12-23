package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class FileDeleteFailedException extends BinaryContentException {
    public FileDeleteFailedException(UUID binaryContentId, Throwable cause) {
        super(ErrorCode.FILE_DELETE_FAILED, Map.of("binaryContentId", binaryContentId), cause);
    }
}
