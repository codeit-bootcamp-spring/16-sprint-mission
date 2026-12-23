package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class EmailAlreadyExistsException extends UserException {

    public EmailAlreadyExistsException(UUID userId) {
        super(
                ErrorCode.EMAIL_ALREADY_EXISTS,
                userId == null ? Map.of() : Map.of("userId", userId)
        );
    }
}