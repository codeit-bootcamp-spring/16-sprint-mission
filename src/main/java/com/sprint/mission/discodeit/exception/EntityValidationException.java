package com.sprint.mission.discodeit.exception;

import java.util.Map;

public class EntityValidationException extends DiscodeitException {

    public EntityValidationException(String reason) {
        super(ErrorCode.VALIDATION_FAILED, Map.of("reason", reason));
    }
}
