package com.sprint.mission.discodeit.exception.user;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

// 사용자 도메인의 예외를 묶는 부모 클래스
public abstract class UserException extends DiscodeitException {
    protected UserException(ErrorCode code, Map<String, Object> details) {
        super(code, details);
    }
}
