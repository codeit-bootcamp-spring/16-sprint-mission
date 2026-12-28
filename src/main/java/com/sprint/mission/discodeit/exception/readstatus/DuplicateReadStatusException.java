package com.sprint.mission.discodeit.exception.readstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.util.Map;
import java.util.UUID;

public class DuplicateReadStatusException extends ReadStatusException {
    public DuplicateReadStatusException(Map<String, Object> details) {
        super(ErrorCode.DUPLICATE_READ_STATUS, details);
    }

    public static DuplicateReadStatusException of(UUID userId, UUID channelId) {
        return new DuplicateReadStatusException(Map.of("userId", userId, "channelId", channelId));
    }
}
