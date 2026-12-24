package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.exception.user.UserException;

import java.util.Map;
import java.util.UUID;

public class UserStatusAlreadyExistsException extends UserException {
    public UserStatusAlreadyExistsException(UUID userId) {
        super(ErrorCode.USER_STATUS_ALREADY_EXISTS,
                ErrorCode.USER_STATUS_ALREADY_EXISTS.getMessage() + " userId: " + userId,
                Map.of("userId", userId));
    }
}
