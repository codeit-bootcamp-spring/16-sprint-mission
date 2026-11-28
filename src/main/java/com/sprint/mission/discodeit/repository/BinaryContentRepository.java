package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BinaryContentRepository {
    void save(BinaryContent binaryContent);

    Optional<BinaryContent> findById(UUID id);

    List<BinaryContent> findAll();

    boolean existsById(UUID id);

    boolean deleteById(UUID id);

    default Optional<BinaryContentMetadata> findMetadataById(UUID id) {
        return findById(id).map(BinaryContentMetadata::from);
    }

    default Optional<Path> findFilePathById(UUID id) {
        return Optional.empty();
    }
}
