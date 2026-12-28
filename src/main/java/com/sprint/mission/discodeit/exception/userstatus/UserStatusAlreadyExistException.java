package com.sprint.mission.discodeit.exception.userstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;

public class UserStatusAlreadyExistException extends UserStatusException {
    public UserStatusAlreadyExistException(String field, String value) {
        super(ErrorCode.DUPLICATE_USER_STATUS);
        addDetail(field, value);
    }
}
