package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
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

    @Query("""
            select new com.sprint.mission.discodeit.entity.BinaryContentMetadata(
                b.id, b.createdAt, b.fileName, b.contentType, b.size
            )
            from BinaryContent b where b.id in :ids
            """)
    List<BinaryContentMetadata> findAllMetadataByIds(@Param("ids") Collection<UUID> ids);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            delete from binary_contents b
            where b.id in (:ids)
              and not exists (select 1 from users u where u.profile_id = b.id)
              and not exists (select 1 from message_attachments ma where ma.attachment_id = b.id)
            """, nativeQuery = true)
    void deleteUnreferencedByIds(@Param("ids") Collection<UUID> ids);
}
