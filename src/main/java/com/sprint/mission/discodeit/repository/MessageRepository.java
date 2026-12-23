package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findAllByChannel_IdOrderByCreatedAtAsc(UUID channelId);

    Slice<Message> findByChannel_Id(UUID channelId, Pageable pageable);

    Slice<Message> findByChannel_IdAndCreatedAtLessThan(UUID channelId, Instant createdAt, Pageable pageable);

    @Query(value = """
            select m.* from messages m
            where m.channel_id = :channelId
              and (m.created_at, m.id) < (:createdAt, :id)
            order by m.created_at desc, m.id desc
            """, nativeQuery = true)
    Slice<Message> findBeforeCursor(@Param("channelId") UUID channelId,
                                    @Param("createdAt") Instant createdAt,
                                    @Param("id") UUID id,
                                    Pageable pageable);

    @Query("""
            select m.id from Message m
            where m.channel.id = :channelId and m.createdAt = :createdAt
            """)
    List<UUID> findIdsAtTimestamp(@Param("channelId") UUID channelId,
                                  @Param("createdAt") Instant createdAt,
                                  Pageable pageable);

    Optional<Message> findFirstByChannel_IdOrderByCreatedAtDesc(UUID channelId);

    @Query("""
            select m.channel.id as channelId, max(m.createdAt) as createdAt
            from Message m where m.channel.id in :channelIds group by m.channel.id
            """)
    List<LatestMessage> findLatestByChannelIds(@Param("channelIds") Collection<UUID> channelIds);

    @Query("""
            select m.id as messageId, attachment.id as attachmentId
            from Message m join m.attachments attachment where m.id in :messageIds
            """)
    List<AttachmentId> findAttachmentIds(@Param("messageIds") Collection<UUID> messageIds);

    interface LatestMessage {
        UUID getChannelId();
        Instant getCreatedAt();
    }

    interface AttachmentId {
        UUID getMessageId();
        UUID getAttachmentId();
    }
}
