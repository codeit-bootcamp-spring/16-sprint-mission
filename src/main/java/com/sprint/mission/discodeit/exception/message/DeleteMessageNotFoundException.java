package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class DeleteMessageNotFoundException extends MessageException {
    public DeleteMessageNotFoundException(UUID messageId) {
        super(ErrorCode.DELETE_MESSAGE_NOT_FOUND, Map.of("messageId", messageId));
    }
}
