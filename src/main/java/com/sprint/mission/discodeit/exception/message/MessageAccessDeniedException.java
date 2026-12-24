package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class MessageAccessDeniedException extends MessageException {
    public MessageAccessDeniedException(UUID channelId) {
        super(ErrorCode.MESSAGE_ACCESS_DENIED, Map.of("channelId", channelId));
    }
}
