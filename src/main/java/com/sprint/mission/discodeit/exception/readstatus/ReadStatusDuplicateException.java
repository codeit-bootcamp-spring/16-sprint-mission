package com.sprint.mission.discodeit.exception.readstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;
import java.util.UUID;

public class ReadStatusDuplicateException extends ReadStatusException{

    public ReadStatusDuplicateException(UUID statusId) {
        super(ErrorCode.DUPLICATE_READSTATUS, Map.of("statusId", statusId));
    }

}
