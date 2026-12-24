package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class InvalidCursorPageException extends MessageException {
    public InvalidCursorPageException() {
        super(ErrorCode.INVALID_CURSOR_PAGE, Map.of());
    }
}
