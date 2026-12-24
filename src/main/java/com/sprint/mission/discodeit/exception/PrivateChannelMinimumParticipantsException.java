package com.sprint.mission.discodeit.exception;

public final class PrivateChannelMinimumParticipantsException extends IllegalArgumentException {

    public PrivateChannelMinimumParticipantsException() {
        super(ErrorCode.PRIVATE_CHANNEL_MIN_PARTICIPANTS.getMessage());
    }
}
