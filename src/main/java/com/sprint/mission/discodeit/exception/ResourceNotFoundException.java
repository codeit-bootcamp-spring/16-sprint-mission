package com.sprint.mission.discodeit.exception;

import java.util.Map;

public class ResourceNotFoundException extends DiscodeitException {

    public ResourceNotFoundException(String message) {
        this(message, Map.of());
    }

    public ResourceNotFoundException(String message, Map<String, Object> details) {
        super(ErrorCode.RESOURCE_NOT_FOUND, message, details);
    }
}
