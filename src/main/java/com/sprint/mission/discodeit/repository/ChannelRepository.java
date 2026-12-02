package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<Channel, UUID> {
    @Query("SELECT c FROM Channel c " +
            "LEFT JOIN ReadStatus rs " +
            "ON rs.channel = c AND rs.user.id = :userId " +
            "WHERE (c.type = 'PUBLIC' " +
            "OR (c.type = 'PRIVATE' AND rs.id IS NOT NULL)) " +
            "AND c.createdAt < :cursor " +
            "ORDER BY c.createdAt DESC ")
    Slice<Channel> findAllByUserIdWithCursor(UUID userId, Instant cursor, Pageable pageable);
}
