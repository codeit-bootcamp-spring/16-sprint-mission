package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class UsernameAlreadyExistsException extends UserException {

    public UsernameAlreadyExistsException(UUID userId) {
        super(
                ErrorCode.USERNAME_ALREADY_EXISTS,
                userId == null ? Map.of() : Map.of("userId", userId)
        );
    }
}