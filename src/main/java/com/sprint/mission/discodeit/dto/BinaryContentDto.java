package com.sprint.mission.discodeit.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;

import java.util.UUID;

public record BinaryContentDto(
        UUID id,
        String fileName,
        Long size,
        String contentType,
        @JsonInclude(JsonInclude.Include.NON_NULL) byte[] bytes
) {
    public static BinaryContentDto fromMetadata(BinaryContentMetadata metadata) {
        return new BinaryContentDto(metadata.id(), metadata.fileName(), metadata.size(), metadata.contentType(), null);
    }
}
