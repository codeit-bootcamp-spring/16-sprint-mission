package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    Optional<Message> findTopByChannelIdOrderByCreatedAtDesc(UUID channelId);

    Slice<Message> findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(UUID channelId,
                                                                              Instant cursor,
                                                                              Pageable pageable);
}
