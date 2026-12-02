package com.sprint.mission.discodeit.entity;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

public record BinaryContentMetadata(
        UUID id,
        Instant createdAt,
        String fileName,
        String contentType,
        long size
) implements Serializable {
    private static final long serialVersionUID = 1L;

    public static BinaryContentMetadata from(BinaryContent content) {
        return new BinaryContentMetadata(content.getId(), content.getCreatedAt(),
                content.getFileName(), content.getContentType(), content.getSize());
    }
}
