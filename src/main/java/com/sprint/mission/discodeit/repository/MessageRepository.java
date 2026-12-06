package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    List<Message> findAllByChannelId(UUID channelId);

    @EntityGraph(attributePaths = {"author", "author.status", "author.profile"})
    Slice<Message> findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(UUID channelId,
                                                                              Instant cursor,
                                                                              Pageable pageable);

    @Query("SELECT m FROM Message m " +
            "WHERE m.channel IN :channels " +
            "AND m.createdAt = (SELECT MAX(m2.createdAt) FROM Message m2 WHERE m2.channel = m.channel)")
    List<Message> findLatestMessagesByChannels(List<Channel> channels);

    @Query("SELECT m FROM Message m " +
            "LEFT JOIN FETCH m.attachments " +
            "WHERE m IN :messages")
    List<Message> fetchAttachmentsByMessages(List<Message> messages);
}
