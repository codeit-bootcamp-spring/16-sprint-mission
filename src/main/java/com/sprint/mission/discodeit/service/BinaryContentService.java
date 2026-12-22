package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;

import java.util.List;
import java.util.UUID;

public interface BinaryContentService {

    BinaryContentDto find(UUID binaryContentId);

    List<BinaryContentDto> findAllById(
            List<UUID> binaryContentIds
    );
}
