package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.*;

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

    // 메시지를 조회할 때, 채널, 작성자, 작성자의 프로필과 사용자 상태까지 함께 로딩
    @EntityGraph(attributePaths = {
            "channel",
            "author",
            "author.profile",
            "author.userStatus"
    })
    Slice<Message> findAllByChannelId(
            UUID channelId,
            Pageable pageable
    );

    // attachments는 별도로 조회, 메시지 하나에 여러 첨부파일이 존재하기때문에 별로도 로딩
    @EntityGraph(attributePaths = {"attachments"})
    List<Message> findAllByIdIn(Collection<UUID> messageIds);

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
