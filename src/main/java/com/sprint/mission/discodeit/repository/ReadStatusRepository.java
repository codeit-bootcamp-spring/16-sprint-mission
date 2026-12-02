package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadStatusRepository extends JpaRepository<ReadStatus, UUID> {

    Optional<ReadStatus> findByUser_IdAndChannel_Id(UUID userId, UUID channelId);

    List<ReadStatus> findAllByUser_Id(UUID userId);

    @Query("""
            select channel
            from ReadStatus rs
            join rs.channel channel
            where rs.user.id = :userId
            """)
    List<Channel> findChannelsByUserId(@Param("userId") UUID userId);


    @Query("""
            select rs.channel.id as channelId, rs.user.id as userId
            from ReadStatus rs
            where rs.channel.id in :channelIds
            """)
    List<ChannelParticipant> findParticipantsByChannelIds(@Param("channelIds") Collection<UUID> channelIds);

    interface ChannelParticipant {
        UUID getChannelId();
        UUID getUserId();
    }
}
