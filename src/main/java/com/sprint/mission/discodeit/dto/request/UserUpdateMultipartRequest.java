package com.sprint.mission.discodeit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.web.multipart.MultipartFile;

public record UserUpdateMultipartRequest(
        @Schema(implementation = UpdatePart.class)
        UpdatePart userUpdateRequest,
        @Schema(type = "string", format = "binary")
        MultipartFile profile
) {
}
