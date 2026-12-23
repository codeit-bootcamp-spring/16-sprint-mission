package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class UserNotParticipantException extends ChannelException {

    public UserNotParticipantException(UUID userId, UUID channelId) {
        super(ErrorCode.USER_NOT_PARTICIPANT, Map.of("userId", userId, "channelId", channelId));
    }
}
