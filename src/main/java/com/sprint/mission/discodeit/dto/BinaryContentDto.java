package com.sprint.mission.discodeit.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.UUID;

public record BinaryContentDto(
        UUID id,
        String fileName,
        Long size,
        String contentType,
        @JsonInclude(JsonInclude.Include.NON_NULL) byte[] bytes
) {
}
