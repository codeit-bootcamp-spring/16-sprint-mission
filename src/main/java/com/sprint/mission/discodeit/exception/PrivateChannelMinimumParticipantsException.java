package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.exception.channel.ChannelException;

import java.util.Map;

public final class PrivateChannelMinimumParticipantsException extends ChannelException {

    public PrivateChannelMinimumParticipantsException() {
        super(ErrorCode.PRIVATE_CHANNEL_MIN_PARTICIPANTS,
                ErrorCode.PRIVATE_CHANNEL_MIN_PARTICIPANTS.getMessage(), Map.of());
    }
}
