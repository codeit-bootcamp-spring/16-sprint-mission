package com.sprint.mission.discodeit.exception.message;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

// 메시지 도메인의 예외를 묶는 부모 클래스
public abstract class MessageException extends DiscodeitException {
    protected MessageException(ErrorCode code, Map<String, Object> details) {
        super(code, details);
    }
}
