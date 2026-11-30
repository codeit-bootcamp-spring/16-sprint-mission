package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    List<Message> findAllByChannelId(UUID channelId);

    Optional<Message> findFirstByChannelIdOrderByCreatedAtDesc(UUID channelId);

    Optional<Message> findFirstByChannelOrderByCreatedAtDesc(Channel channel);

    /*
    Page<Message> findAllByChannelId(
            UUID channelId,
            Pageable pageable
    );
     */

    Slice<Message> findAllByChannelId(
            UUID channelId,
            Pageable pageable
    );

    @Query(value = """
        /* 채널별로 가장 최신 메세지의 발송 시각을 조회합니다. */
        SELECT channel_id, MAX(created_at) AS last_message_at
        FROM messages
        WHERE channel_id IN (:channelIds)
        GROUP BY channel_id
        """, nativeQuery = true)
    List<Object[]> findLastMessageAtByChannelIds(@Param("channelIds") List<UUID> channelIds);

    void deleteAllByChannelId(UUID channelId);
}
