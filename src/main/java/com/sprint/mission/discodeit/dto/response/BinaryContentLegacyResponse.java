package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.entity.BinaryContent;

import java.time.Instant;
import java.util.UUID;

public record BinaryContentLegacyResponse(
        UUID id,
        Instant createdAt,
        String fileName,
        String contentType,
        long size,
        byte[] data
) {
    public static BinaryContentLegacyResponse from(BinaryContent value) {
        return new BinaryContentLegacyResponse(value.getId(), value.getCreatedAt(), value.getFileName(), value.getContentType(), value.getSize(), value.getData());
    }
}
