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

public interface MessageRepository extends JpaRepository<Message, UUID> {
    @EntityGraph(attributePaths = {"author.profile", "author.userStatus"})
    List<Message> findAllByChannelIdOrderByCreatedAtAsc(UUID channelId);

    Slice<Message> findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(UUID channelId, Instant createdAt,Pageable pageable);

    Slice<Message> findAllByChannelIdOrderByCreatedAtDesc(UUID channelId, Pageable pageable);

    @Query("""
            SELECT m.channel.id AS channelId, MAX(m.createdAt) AS lastMessageAt
            FROM Message m
            WHERE m.channel.id IN :channelIds
            GROUP BY m.channel.id
            """)
    List<ChannelLastMessageAt> findLastMessageAtByChannelIdIn(@Param("channelIds") Collection<UUID> channelIds);

    interface ChannelLastMessageAt {
        UUID getChannelId();

        Instant getLastMessageAt();
    }

    @Override
    @EntityGraph(attributePaths = {"author.profile", "author.userStatus"})
    Optional<Message> findById(UUID uuid);
}
