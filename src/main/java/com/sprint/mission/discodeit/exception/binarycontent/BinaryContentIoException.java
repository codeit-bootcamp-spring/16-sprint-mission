package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.io.IOException;
import java.util.Map;

public class BinaryContentIoException extends BinaryContentException {

    public BinaryContentIoException(Map<String, Object> details, IOException cause) {
        super(ErrorCode.BINARY_CONTENT_IO_ERROR, details, cause);
    }
}