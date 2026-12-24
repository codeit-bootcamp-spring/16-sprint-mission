package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public final class PrivateChannelUpdateNotAllowedException extends DiscodeitException {

    public PrivateChannelUpdateNotAllowedException(UUID channelId) {
        super(ErrorCode.INVALID_INPUT, "비공개 채널은 수정할 수 없습니다.", Map.of("channelId", channelId));
    }
}
