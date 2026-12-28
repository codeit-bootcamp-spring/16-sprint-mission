package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;
import java.io.IOException;
import java.util.Map;

public class BinaryContentReadException extends BinaryContentException {
    public BinaryContentReadException(Map<String, Object> details, Throwable cause) {
        super(ErrorCode.BINARY_CONTENT_READ_ERROR, details, cause);
    }

    public static BinaryContentReadException of(String originalFilename, IOException cause) {
        return new BinaryContentReadException(
                Map.of("fileName", originalFilename != null ? originalFilename : "unknown"),
                cause
        );
    }
}
