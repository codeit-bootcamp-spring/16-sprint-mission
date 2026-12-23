package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class AttachmentReadFailedException extends BinaryContentException {
    public AttachmentReadFailedException(Throwable cause) {
        super(ErrorCode.ATTACHMENT_READ_FAILED, Map.of(), cause);
    }
}
