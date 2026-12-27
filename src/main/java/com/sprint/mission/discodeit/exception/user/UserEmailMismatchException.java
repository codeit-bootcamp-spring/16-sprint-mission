package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class UserEmailMismatchException extends UserException {

    public UserEmailMismatchException(Map<String, Object> details) {
        super(ErrorCode.USER_EMAIL_MISMATCH, details);
    }
}