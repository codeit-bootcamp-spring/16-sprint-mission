package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.dto.BinaryContentDownload;

import java.util.List;
import java.util.UUID;

public interface BinaryContentService {

    BinaryContent create(BinaryContentCreateRequest request);

    BinaryContent findById(UUID id);

    List<BinaryContent> findAllByIdIn(List<UUID> ids);

    void delete(UUID id);

    void deleteUnreferencedByIds(List<UUID> ids);

    BinaryContentMetadata findMetadataById(UUID id);

    List<BinaryContentMetadata> findAllMetadataByIdIn(List<UUID> ids);

    BinaryContentDownload download(UUID id);
}
