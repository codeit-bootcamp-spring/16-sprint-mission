package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class MessageContentRequiredException extends MessageException {
    public MessageContentRequiredException() {
        super(ErrorCode.MESSAGE_CONTENT_REQUIRED, Map.of());
    }
}
