package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

// 바이너리 콘텐츠 도메인의 예외를 묶는 부모 클래스
public abstract class BinaryContentException extends DiscodeitException {
    protected BinaryContentException(ErrorCode code, Map<String, Object> details) {
        super(code, details);
    }

    protected BinaryContentException(ErrorCode code, Map<String, Object> details, Throwable cause) {
        super(code, details, cause);
    }
}
