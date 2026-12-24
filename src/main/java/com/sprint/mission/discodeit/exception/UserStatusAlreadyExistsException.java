package com.sprint.mission.discodeit.exception;

import java.util.Map;
import java.util.UUID;

public class UserStatusAlreadyExistsException extends DiscodeitException {
    public UserStatusAlreadyExistsException(UUID userId) {
        super(ErrorCode.USER_STATUS_ALREADY_EXISTS,
                ErrorCode.USER_STATUS_ALREADY_EXISTS.getMessage() + " userId: " + userId,
                Map.of("userId", userId));
    }
}
