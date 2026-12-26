package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class PrivateChannelCannotBeJoinedException extends ChannelException {

    public PrivateChannelCannotBeJoinedException(UUID channelId, UUID userId) {
        super(ErrorCode.PRIVATE_CHANNEL_CANNOT_BE_JOINED, Map.of("channelId", channelId, "userId", userId));
    }
}
