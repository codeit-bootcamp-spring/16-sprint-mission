package com.sprint.mission.discodeit.dto.binaryContent;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record BinaryContentDto(
        UUID id,

        @Schema(example = "cat.jpg")
        String fileName,

        @Schema(example = "4685")
        Long size,

        @Schema(example = "image/jpeg")
        String contentType,

        @Schema(example = "ZXhhbXBsZQ==")
        byte[] bytes
) {
}
