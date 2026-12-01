package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface BinaryContentRepository extends JpaRepository<BinaryContent, UUID> {

    @Query("""
            select new com.sprint.mission.discodeit.entity.BinaryContentMetadata(
                b.id, b.createdAt, b.fileName, b.contentType, b.size
            )
            from BinaryContent b
            where b.id = :id
            """)
    Optional<BinaryContentMetadata> findMetadataById(@Param("id") UUID id);
}
