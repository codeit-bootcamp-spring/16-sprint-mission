package com.sprint.mission.discodeit.exception;

import java.util.Map;

public final class PrivateChannelMinimumParticipantsException extends DiscodeitException {

    public PrivateChannelMinimumParticipantsException() {
        super(ErrorCode.PRIVATE_CHANNEL_MIN_PARTICIPANTS,
                ErrorCode.PRIVATE_CHANNEL_MIN_PARTICIPANTS.getMessage(), Map.of());
    }
}
