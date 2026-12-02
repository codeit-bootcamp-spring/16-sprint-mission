package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.entity.BinaryContentMetadata;

import java.time.Instant;
import java.util.UUID;

public record BinaryContentMetadataResponse(
        UUID id,
        Instant createdAt,
        String fileName,
        long size,
        String contentType,
        String downloadUrl
) {
    public static BinaryContentMetadataResponse from(BinaryContentMetadata metadata) {
        return new BinaryContentMetadataResponse(
                metadata.id(), metadata.createdAt(), metadata.fileName(),
                metadata.size(), metadata.contentType(),
                "/api/binaryContents/" + metadata.id() + "/download"
        );
    }
}
