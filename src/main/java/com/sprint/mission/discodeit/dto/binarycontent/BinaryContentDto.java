package com.sprint.mission.discodeit.dto.binarycontent;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.UUID;

@Builder
public record BinaryContentDto(

        @Schema(description = "파일 ID")
        UUID id,

        @Schema(description = "파일 이름", example = "profile.png")
        String fileName,

        @Schema(description = "파일 크기(Byte)", example = "1024")
        Long size,

        @Schema(description = "파일 MIME 타입", example = "image/png")
        String contentType
) {
}
