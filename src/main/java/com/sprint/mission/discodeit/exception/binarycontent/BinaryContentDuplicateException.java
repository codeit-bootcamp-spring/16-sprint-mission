package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class BinaryContentDuplicateException extends BinaryContentException {

    public BinaryContentDuplicateException(UUID binaryContentId) {
        super(ErrorCode.DUPLICATE_CONTENT, Map.of("binaryContentId", binaryContentId));
    }

}
