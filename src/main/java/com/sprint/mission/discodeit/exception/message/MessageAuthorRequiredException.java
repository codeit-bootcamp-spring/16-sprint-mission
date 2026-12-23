package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class MessageAuthorRequiredException extends MessageException {
    public MessageAuthorRequiredException() {
        super(ErrorCode.MESSAGE_AUTHOR_REQUIRED, Map.of());
    }
}
