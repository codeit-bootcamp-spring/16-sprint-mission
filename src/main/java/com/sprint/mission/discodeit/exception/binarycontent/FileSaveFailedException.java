package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class FileSaveFailedException extends BinaryContentException {
    public FileSaveFailedException(UUID binaryContentId, Throwable cause) {
        super(ErrorCode.FILE_SAVE_FAILED, Map.of("binaryContentId", binaryContentId), cause);
    }
}
