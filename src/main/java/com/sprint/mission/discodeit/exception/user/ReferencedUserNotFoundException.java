package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class ReferencedUserNotFoundException extends UserException {
    public ReferencedUserNotFoundException(UUID userId) {
        super(ErrorCode.REFERENCED_USER_NOT_FOUND, Map.of("userId", userId));
    }
}
