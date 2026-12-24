package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class UsernameRequiredException extends UserException {
    public UsernameRequiredException() {
        super(ErrorCode.USERNAME_REQUIRED, Map.of());
    }
}
