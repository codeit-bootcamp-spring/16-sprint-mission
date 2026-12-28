package com.sprint.mission.discodeit.exception.userstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public final class UserStatusAlreadyExistsException extends UserStatusException {

    public UserStatusAlreadyExistsException(UUID userId) {
        super(ErrorCode.DUPLICATE_USER_STATUS, Map.of("userId", userId));

    }
}
