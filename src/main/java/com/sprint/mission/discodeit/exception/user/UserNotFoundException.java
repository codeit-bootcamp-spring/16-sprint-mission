package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public final class UserNotFoundException extends UserException {

    public UserNotFoundException(UUID userId) {
        super(ErrorCode.RESOURCE_NOT_FOUND, "사용자를 찾을 수 없습니다.", Map.of("userId", userId));
    }
}
