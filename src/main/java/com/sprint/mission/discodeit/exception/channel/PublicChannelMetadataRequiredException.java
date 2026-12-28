package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;

public class PublicChannelMetadataRequiredException extends ChannelException {
    public PublicChannelMetadataRequiredException(Map<String, Object> details) {
        super(ErrorCode.PUBLIC_CHANNEL_METADATA_REQUIRED, details);
    }

    public static PublicChannelMetadataRequiredException withChannelType(ChannelType channelType) {
        return new PublicChannelMetadataRequiredException(Map.of("channelType", channelType));
    }
}
