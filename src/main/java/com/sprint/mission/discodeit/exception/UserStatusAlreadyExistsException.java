package com.sprint.mission.discodeit.exception;

import java.util.UUID;

public class UserStatusAlreadyExistsException extends RuntimeException {
    public UserStatusAlreadyExistsException(UUID userId) {
        super(ErrorCode.USER_STATUS_ALREADY_EXISTS.getMessage() + " userId: " + userId);
    }
}
