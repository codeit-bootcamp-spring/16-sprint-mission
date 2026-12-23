package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class ProfileReadFailedException extends BinaryContentException {
    public ProfileReadFailedException(Throwable cause) {
        super(ErrorCode.PROFILE_READ_FAILED, Map.of(), cause);
    }
}
