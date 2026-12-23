package com.sprint.mission.discodeit.exception.userstatus;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

// 사용자 상태 도메인의 예외를 묶는 부모 클래스
public abstract class UserStatusException extends DiscodeitException {
    protected UserStatusException(ErrorCode code, Map<String, Object> details) {
        super(code, details);
    }
}
