package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository
        extends JpaRepository<Message, UUID> {

    Slice<Message> findByChannel_Id(
            UUID channelId,
            Pageable pageable
    );

    Slice<Message> findByChannel_IdAndCreatedAtLessThan(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    );

    Slice<Message> findByChannel_IdAndCreatedAtGreaterThan(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "author",
            "author.profile",
            "author.status",
            "attachments"
    })
    @Query("""
            SELECT DISTINCT m
            FROM Message m
            WHERE m.id IN :ids
            """)
    List<Message> findAllWithDetailsByIdIn(
            @Param("ids") Collection<UUID> ids
    );

    @Override
    @EntityGraph(attributePaths = {
            "author",
            "author.profile",
            "author.status",
            "attachments"
    })
    Optional<Message> findById(UUID id);

    @Query("""
            SELECT DISTINCT m
            FROM Message m
            LEFT JOIN FETCH m.attachments
            WHERE m.channel.id = :channelId
            """)
    List<Message> findAllForDeletionByChannelId(
            @Param("channelId") UUID channelId
    );

    @Query("""
            SELECT m.channel.id, MAX(m.createdAt)
            FROM Message m
            WHERE m.channel.id IN :channelIds
            GROUP BY m.channel.id
            """)
    List<Object[]> findLastMessageTimesByChannelIds(
            @Param("channelIds") Collection<UUID> channelIds
    );
}