package com.sprint.mission.discodeit.exception.binarycontent;

import com.sprint.mission.discodeit.exception.ErrorCode;

import java.util.Map;

public class BinaryContentsNotFoundException extends BinaryContentException {
    public BinaryContentsNotFoundException() {
        super(ErrorCode.BINARY_CONTENTS_NOT_FOUND, Map.of());
    }
}
