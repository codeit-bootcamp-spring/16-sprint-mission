package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public final class UserAlreadyExistsException extends UserException {

    private UserAlreadyExistsException(String field, String message) {
        super(ErrorCode.DUPLICATE_USER, message, Map.of("field", field));
    }

    public static UserAlreadyExistsException forUsername() {
        return new UserAlreadyExistsException("username", "이미 사용 중인 사용자 이름입니다.");
    }

    public static UserAlreadyExistsException forEmail() {
        return new UserAlreadyExistsException("email", "이미 사용 중인 이메일입니다.");
    }
}
