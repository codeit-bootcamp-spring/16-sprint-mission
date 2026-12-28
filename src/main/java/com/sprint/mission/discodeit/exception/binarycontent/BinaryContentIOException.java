package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.io.IOException;
import java.util.Map;

public final class BinaryContentIOException extends BinaryContentException {

    public BinaryContentIOException(IOException cause) {
        super(ErrorCode.BINARY_CONTENT_IO_FAILURE, Map.of(), cause);
    }
}
