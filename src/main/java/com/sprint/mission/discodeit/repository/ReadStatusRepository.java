package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.ReadStatus;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadStatusRepository extends JpaRepository<ReadStatus, UUID> {

    Optional<ReadStatus> findByUserIdAndChannelId(
            UUID userId, UUID channelId
    );

    @EntityGraph(attributePaths = "channel")
    List<ReadStatus> findByUserId(UUID userId);

    @EntityGraph(attributePaths = {
            "user",
            "user.status",
            "user.profile"
    })
    List<ReadStatus> findByChannelId(UUID channelId);

    @EntityGraph(attributePaths = {
            "user",
            "user.status",
            "user.profile"
    })
    List<ReadStatus> findByChannelIdIn(List<UUID> channelIds);

    void deleteByChannelId(UUID channelId);
}
