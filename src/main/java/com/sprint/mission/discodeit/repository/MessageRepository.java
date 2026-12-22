package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findByChannelId(UUID channelId);

    @EntityGraph(attributePaths = {
            "author",
            "author.status",
            "author.profile"
    })
    Slice<Message> findByChannelId(
            UUID channelId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {
            "author",
            "author.status",
            "author.profile"
    })
    Slice<Message> findByChannelIdAndCreatedAtBefore(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    );

    @Query("""
            SELECT MAX(m.createdAt)
            FROM Message m
            WHERE m.channel.id = :channelId
            """)
    Optional<Instant> findLastMessageAtByChannelId(
            @Param("channelId") UUID channelId
    );

    @Query("""
            SELECT m.channel.id, MAX(m.createdAt)
            FROM Message m
            WHERE m.channel.id IN :channelIds
            GROUP BY m.channel.id
            """)
    List<Object[]> findLastMessageAtByChannelIds(
            @Param("channelIds") List<UUID> channelIds
    );
}