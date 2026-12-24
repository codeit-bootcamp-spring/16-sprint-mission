package com.sprint.mission.discodeit.exception.readstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class PrivateChannelReadStatusException extends ReadStatusException {
    public PrivateChannelReadStatusException(UUID channelId) {
        super(ErrorCode.PRIVATE_CHANNEL_READ_STATUS, Map.of("channelId", channelId));
    }
}
