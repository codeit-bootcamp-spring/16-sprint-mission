package com.sprint.mission.discodeit.exception.readstatus;

import com.sprint.mission.discodeit.exception.ErrorCode;

public class ReadStatusAlreadyExistException extends ReadStatusException {
    public ReadStatusAlreadyExistException(String field, String value) {
        super(ErrorCode.DUPLICATE_READ_STATUS);
        addDetail(field, value);
    }
}
