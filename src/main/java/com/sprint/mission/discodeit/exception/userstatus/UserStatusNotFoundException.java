package com.sprint.mission.discodeit.exception.userstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class UserStatusNotFoundException extends UserStatusException {

    public UserStatusNotFoundException(String field, UUID value) {
        super(ErrorCode.USERSTATUS_NOT_FOUND, Map.of(field, value));
    }

}
