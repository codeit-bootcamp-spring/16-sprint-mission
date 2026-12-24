package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class CursorTimestampRequiredException extends MessageException {
    public CursorTimestampRequiredException() {
        super(ErrorCode.CURSOR_TIMESTAMP_REQUIRED, Map.of());
    }
}
