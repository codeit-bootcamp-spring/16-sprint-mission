package com.sprint.mission.discodeit.exception;

public final class MessageAttachmentTooLargeException extends RuntimeException {

    private final long maxBytes;

    public MessageAttachmentTooLargeException(long maxBytes) {
        super("메시지 첨부 파일은 파일당 최대 %d바이트까지 가능합니다.".formatted(maxBytes));
        this.maxBytes = maxBytes;
    }

    public long maxBytes() {
        return maxBytes;
    }
}
