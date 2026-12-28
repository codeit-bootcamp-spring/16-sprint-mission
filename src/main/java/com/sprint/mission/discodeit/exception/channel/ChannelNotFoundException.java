package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public final class ChannelNotFoundException extends ChannelException {

    public ChannelNotFoundException(UUID channelId) {
        super(ErrorCode.RESOURCE_NOT_FOUND, "채널을 찾을 수 없습니다: " + channelId, Map.of("channelId", channelId));
    }
}
