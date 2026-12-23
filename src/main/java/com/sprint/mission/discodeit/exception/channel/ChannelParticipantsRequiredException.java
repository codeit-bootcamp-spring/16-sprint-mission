package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class ChannelParticipantsRequiredException extends ChannelException {
    public ChannelParticipantsRequiredException() {
        super(ErrorCode.CHANNEL_PARTICIPANTS_REQUIRED, Map.of());
    }
}
