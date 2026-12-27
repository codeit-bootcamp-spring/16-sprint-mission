package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class PublicChannelNameDuplicateException extends ChannelException {

    public PublicChannelNameDuplicateException(String channelName) {
        super(ErrorCode.DUPLICATE_CHANNEL_NAME, Map.of("channelName", channelName));
    }

}
