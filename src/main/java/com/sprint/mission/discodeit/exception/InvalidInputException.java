package com.sprint.mission.discodeit.exception;

import java.util.Map;

public final class InvalidInputException extends DiscodeitException {

    public InvalidInputException(String message) {
        super(ErrorCode.INVALID_INPUT, message, Map.of());
    }
}
