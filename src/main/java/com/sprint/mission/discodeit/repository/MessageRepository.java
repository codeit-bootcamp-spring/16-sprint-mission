package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

  List<Message> findAllByChannelId(UUID channelId);

  void deleteAllByChannelId(UUID channelId);

  Optional<LastMessageAt> findTopByChannel_IdOrderByCreatedAtDesc(UUID channelId);

  interface LastMessageAt {
    Instant getCreatedAt();
  }

  Slice<Message> findAllByChannelId(UUID channelId, Pageable pageable);
}
