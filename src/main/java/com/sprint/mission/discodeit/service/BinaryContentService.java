package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;

import java.util.List;
import java.util.UUID;

public interface BinaryContentService {
    BinaryContent create(BinaryContentDto.Request request);

    BinaryContentDto.Response find(UUID contentId);

    List<BinaryContentDto.Response> findAllByIdIn(List<UUID> contentIds);

    void delete(UUID contentId);
}
