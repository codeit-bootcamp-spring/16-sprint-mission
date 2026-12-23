package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class PageableRequiredException extends MessageException {
    public PageableRequiredException() {
        super(ErrorCode.PAGEABLE_REQUIRED, Map.of());
    }
}
