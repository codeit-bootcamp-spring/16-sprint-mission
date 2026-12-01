package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;

import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends CrudRepository<Message, UUID> {

    List<Message> findByChannelId(UUID channelId);

    Optional<Message> findFirstByChannelIdOrderByCreatedAtDesc(UUID channelId);
}
