package com.sprint.mission.discodeit.exception.channel;

import com.sprint.mission.discodeit.exception.DiscodeitException;
import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

// 채널 도메인의 예외를 묶는 부모 클래스
public abstract class ChannelException extends DiscodeitException {
    protected ChannelException(ErrorCode code, Map<String, Object> details) {
        super(code, details);
    }
}
