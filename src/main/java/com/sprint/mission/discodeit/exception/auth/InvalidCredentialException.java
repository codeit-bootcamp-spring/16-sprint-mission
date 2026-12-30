package com.sprint.mission.discodeit.exception.auth;

import com.sprint.mission.discodeit.exception.ErrorCode;

public class InvalidCredentialException extends AuthException {
    public InvalidCredentialException() {
        super(ErrorCode.INVALID_CREDENTIALS);
    }
}
