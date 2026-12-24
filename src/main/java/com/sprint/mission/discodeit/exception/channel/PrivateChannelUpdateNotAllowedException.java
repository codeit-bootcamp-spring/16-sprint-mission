package com.sprint.mission.discodeit.exception.channel;

public final class PrivateChannelUpdateNotAllowedException extends IllegalArgumentException {

    public PrivateChannelUpdateNotAllowedException() {
        super("비공개 채널은 수정할 수 없습니다.");
    }
}
