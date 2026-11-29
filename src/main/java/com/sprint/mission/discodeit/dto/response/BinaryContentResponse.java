package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.entity.BinaryContent;
import java.time.Instant;
import java.util.UUID;

public record BinaryContentResponse(
        UUID id,
        Instant createdAt,
        String fileName,
        long size,
        String contentType,
        byte[] bytes
) {
    public BinaryContentResponse(BinaryContent content) {
        this(content.getId(), content.getCreatedAt(), content.getFileName(),
                content.getSize(), content.getContentType(), content.getData());
    }
}
