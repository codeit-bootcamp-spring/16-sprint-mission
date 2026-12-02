package com.sprint.mission.discodeit.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public record MessageCreateMultipartBody(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) MessagePart messageCreateRequest,
        List<MultipartFile> attachments
) {
}
