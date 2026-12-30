package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

public class FileProcessingException extends BinaryContentException {
    public FileProcessingException(String fileName, Throwable cause) {
        super(ErrorCode.FILE_PROCESSING_ERROR, cause);
        addDetail("fileName", fileName);
    }
}
