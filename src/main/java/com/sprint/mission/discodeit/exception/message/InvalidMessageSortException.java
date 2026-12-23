package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class InvalidMessageSortException extends MessageException {
    public InvalidMessageSortException() {
        super(ErrorCode.INVALID_MESSAGE_SORT, Map.of());
    }
}
