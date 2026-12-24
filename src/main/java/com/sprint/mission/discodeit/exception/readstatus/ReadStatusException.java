package com.sprint.mission.discodeit.exception.readstatus;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

// 읽음 상태 도메인의 예외를 묶는 부모 클래스
public abstract class ReadStatusException extends DiscodeitException {
    protected ReadStatusException(ErrorCode code, Map<String, Object> details) {
        super(code, details);
    }
}
