package com.sprint.mission.discodeit.exception;

public final class PrivateChannelMinimumParticipantsException extends IllegalArgumentException {

    public PrivateChannelMinimumParticipantsException() {
        super("비공개 채널에는 서로 다른 사용자 2명 이상이 필요합니다.");
    }
}
