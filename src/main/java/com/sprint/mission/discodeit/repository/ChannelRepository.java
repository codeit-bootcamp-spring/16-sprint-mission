package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<Channel, UUID> {
    @Query("""
            SELECT c FROM Channel c
            WHERE c.type = com.sprint.mission.discodeit.entity.ChannelType.PUBLIC
               OR c.id IN (SELECT rs.channel.id FROM ReadStatus rs WHERE rs.user.id = :userId)
            """)
    List<Channel> findAllByUserId(@Param("userId") UUID userId);
}
