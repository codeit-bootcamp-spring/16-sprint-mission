package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadStatusRepository extends JpaRepository<ReadStatus, UUID> {
    Optional<ReadStatus> findByChannelIdAndUserId(UUID channelId, UUID userId);

    List<ReadStatus> findAllByChannelId(UUID channelId);

    List<ReadStatus> findAllByUserId(UUID userId);

    Slice<ReadStatus> findAllByUserIdAndCreatedAtLessThanOrderByCreatedAtDesc(UUID userId, Instant cursor,
                                                                              Pageable pageable);

    @EntityGraph(attributePaths = {"user", "user.status", "user.profile"})
    List<ReadStatus> findAllByChannelIn(List<Channel> channels);
}
