package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    @Override
    @EntityGraph(type = EntityGraph.EntityGraphType.LOAD, attributePaths = "attachments")
    Optional<Message> findById(UUID id);

    @EntityGraph(type = EntityGraph.EntityGraphType.LOAD, attributePaths = "attachments")
    List<Message> findAllByChannel_Id(UUID channelId);

    Optional<Message> findFirstByChannel_IdOrderByCreatedAtDesc(UUID channelId);

    Slice<Message> findAllByChannel_Id(UUID channelId, Pageable pageable);
}