package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;

public final class UserAlreadyExistsException extends UserException {

    public UserAlreadyExistsException() {
        super(ErrorCode.DUPLICATE_USER, Map.of());
    }
}