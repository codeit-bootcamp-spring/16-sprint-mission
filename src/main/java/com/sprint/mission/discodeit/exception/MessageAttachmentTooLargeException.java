package com.sprint.mission.discodeit.exception;

import com.sprint.mission.discodeit.exception.message.MessageException;

import java.util.Map;

public final class MessageAttachmentTooLargeException extends MessageException {

    private final long maxBytes;

    public MessageAttachmentTooLargeException(long maxBytes) {
        super(ErrorCode.UPLOAD_SIZE_EXCEEDED,
                "메시지 첨부 파일은 파일당 최대 %d바이트까지 가능합니다.".formatted(maxBytes),
                Map.of("maxBytes", maxBytes));
        this.maxBytes = maxBytes;
    }

    public long maxBytes() {
        return maxBytes;
    }
}
