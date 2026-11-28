package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import org.springframework.core.io.Resource;

public record BinaryContentDownload(BinaryContentMetadata metadata, Resource resource) {
}
