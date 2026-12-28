package com.sprint.mission.discodeit.exception.userstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public final class UserStatusNotFoundException extends UserStatusException {

    public UserStatusNotFoundException(UUID userStatusId) {
        this(Map.of("userStatusId", userStatusId));
    }

    public static UserStatusNotFoundException forUser(UUID userId) {
        return new UserStatusNotFoundException(Map.of("userId", userId));
    }

    private UserStatusNotFoundException(Map<String, Object> details) {
        super(ErrorCode.USER_STATUS_NOT_FOUND, details);
    }
}
