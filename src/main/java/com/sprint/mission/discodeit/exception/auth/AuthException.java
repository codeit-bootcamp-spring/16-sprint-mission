package com.sprint.mission.discodeit.exception.auth;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

// 인증 도메인의 예외를 묶는 부모 클래스
public abstract class AuthException extends DiscodeitException {
    protected AuthException(ErrorCode code, Map<String, Object> details) {
        super(code, details);
    }
}
