package com.sprint.mission.discodeit.exception.userstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;
import java.util.UUID;

public class DuplicateUserStatusException extends UserStatusException {
    public DuplicateUserStatusException(Map<String, Object> details) {
        super(ErrorCode.DUPLICATE_USER_STATUS, details);
    }

    public static DuplicateUserStatusException withUserId(UUID userId) {
        return new DuplicateUserStatusException(Map.of("userId", userId));
    }
}
