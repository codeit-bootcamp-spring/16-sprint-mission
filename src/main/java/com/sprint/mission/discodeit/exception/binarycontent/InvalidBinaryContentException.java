package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class InvalidBinaryContentException extends BinaryContentException {
    public InvalidBinaryContentException(Map<String, Object> details) {
        super(ErrorCode.INVALID_REQUEST, details);
    }
}
