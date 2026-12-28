package com.sprint.mission.discodeit.exception.auth;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class AuthFailedException extends AuthException {

    public AuthFailedException(String userName) {
        super(ErrorCode.INVALID_CREDENTIALS, Map.of("userName", userName));
    }

}
