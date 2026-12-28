package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.UUID;

public class UserAlreadyExistsException extends UserException {
    public UserAlreadyExistsException(String field, String value) {
        super(ErrorCode.DUPLICATE_USER);
        addDetail(field, value);
    }
}
