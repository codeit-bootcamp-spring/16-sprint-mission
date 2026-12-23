package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class ChannelNameRequiredException extends ChannelException {
    public ChannelNameRequiredException() {
        super(ErrorCode.CHANNEL_NAME_REQUIRED, Map.of());
    }
}
