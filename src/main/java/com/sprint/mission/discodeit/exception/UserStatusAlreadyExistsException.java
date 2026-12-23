package com.sprint.mission.discodeit.exception;

import java.util.UUID;

public class UserStatusAlreadyExistsException extends RuntimeException {
    public UserStatusAlreadyExistsException(UUID userId) {
        super("해당 사용자의 상태가 이미 존재합니다. userId: " + userId);
    }
}
