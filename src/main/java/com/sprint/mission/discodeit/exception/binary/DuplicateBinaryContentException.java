package com.sprint.mission.discodeit.exception.binary;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class DuplicateBinaryContentException extends BinaryContentException {

    public DuplicateBinaryContentException(Map<String, Object> details) {
        super(ErrorCode.DUPLICATE_BINARY_CONTENT, details);
    }
}