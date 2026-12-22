package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;

public class UserAlreadyExistException extends UserException {

    private UserAlreadyExistException(Map<String, Object> details) {
        super(ErrorCode.DUPLICATE_USER, details);
    }

    public static UserAlreadyExistException withEmail(String email) {
        return new UserAlreadyExistException(Map.of("email", email));
    }

    public static UserAlreadyExistException withUsername(String username) {
        return new UserAlreadyExistException(Map.of("username", username));
    }
}