package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public final class BinaryContentAlreadyExistsException extends BinaryContentException {
    public BinaryContentAlreadyExistsException(UUID binaryContentId) {
        super(ErrorCode.DUPLICATE_BINARY_CONTENT, Map.of("fileId", binaryContentId));
    }
}
