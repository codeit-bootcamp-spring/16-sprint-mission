package com.sprint.mission.discodeit.exception.auth;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class AuthenticationUserNotFoundException extends AuthException {
    public AuthenticationUserNotFoundException() {
        super(ErrorCode.AUTHENTICATION_USER_NOT_FOUND, Map.of());
    }
}
