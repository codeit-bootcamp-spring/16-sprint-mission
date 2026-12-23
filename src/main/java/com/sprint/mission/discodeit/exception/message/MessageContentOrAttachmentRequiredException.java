package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class MessageContentOrAttachmentRequiredException extends MessageException {

    public MessageContentOrAttachmentRequiredException(UUID userId, UUID channelId) {
        super(ErrorCode.MESSAGE_CONTENT_OR_ATTACHMENT_REQUIRED, Map.of("userId", userId, "channelId", channelId));
    }
}
