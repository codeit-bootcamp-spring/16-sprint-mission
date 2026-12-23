package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class EmptyMessageException extends MessageException {
    public EmptyMessageException() {
        super(ErrorCode.EMPTY_MESSAGE, Map.of());
    }
}
