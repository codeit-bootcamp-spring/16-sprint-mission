package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class BinaryContentMapper {

    public BinaryContentDto toDto(BinaryContent content) {
        return toDto(content.getId(), content.getFileName(), content.getSize(), content.getContentType());
    }

    public BinaryContentDto toDto(BinaryContentMetadata metadata) {
        return toDto(metadata.id(), metadata.fileName(), metadata.size(), metadata.contentType());
    }

    BinaryContentDto toDto(UUID id, String fileName, Long size, String contentType) {
        return new BinaryContentDto(id, fileName, size, contentType, null);
    }
}
