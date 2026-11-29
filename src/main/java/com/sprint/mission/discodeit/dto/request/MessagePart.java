package com.sprint.mission.discodeit.dto.request;

import java.util.UUID;

public record MessagePart(
        String content,
        UUID channelId,
        UUID authorId
) {
}
