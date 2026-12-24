package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class MessageChannelRequiredException extends MessageException {
    public MessageChannelRequiredException() {
        super(ErrorCode.MESSAGE_CHANNEL_REQUIRED, Map.of());
    }
}
