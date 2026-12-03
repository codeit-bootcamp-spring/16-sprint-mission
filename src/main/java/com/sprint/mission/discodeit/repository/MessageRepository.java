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

    // @EntityGraph를 사용하면 지연 로딩을 하는 대신에 즉시로딩을 합니다.
    // @EntityGraph를 사용하면 기존에 FetchType.LAZY로 설정된 연관 엔티티도
    // 해당 쿼리에서는 즉시 로딩(EAGER)하도록 지정할 수 있습니다.
    // 메시지를 조회할 때, 채널, 작성자, 작성자의 프로필과 사용자 상태까지 함께 로딩.
    // 첨부 파일은 아직 로딩하지 않습니다.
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

    @EntityGraph(attributePaths = {
            "channel",
            "author",
            "author.profile",
            "author.userStatus"
    })
    @Query("""
    /* 특정 채널에서 이전에 조회한 마지막 메시지보다, 더 오래된 메시지를 조회합니다. */
    SELECT m
    FROM messages m
    WHERE m.channel.id = :channelId
      AND (
          m.createdAt < :cursor
          /* createdAt + id 로 복합 커서를 사용합니다 */
          /* 현재 커서가 메시지의 생성 시각과 같다면, 
          메시지의 ID가 현재 커서의 ID 보다 적은 것 까지 불러옵니다 */
          /* 동일한 시각에 생성된 메시지를 처리하기 위함입니다 */
          /* UUID도 정렬이 가능합니다. 
            메시지의 생성 시각이 동일할 때, 가져올 메시지를 구분할 수 있습니다
            메시지 ID (UUID)	                        createdAt
            c1230000-0000-4000-8000-000000000000	09:04:00
            b1230000-0000-4000-8000-000000000000	09:04:00
            a1230000-0000-4000-8000-000000000000	09:04:00
           */
          OR (m.createdAt = :cursor AND m.id < :cursorId)
      )
    ORDER BY m.createdAt DESC, m.id DESC
    """)
    Slice<Message> findAllByChannelIdBeforeCursor(
            @Param("channelId") UUID channelId,
            @Param("cursor") Instant cursor,
            @Param("cursorId") UUID cursorId,
            // 오프셋 페이지네이션은 PageRequest.of(2, 50)으로
            // 시작(OFFSET 100)과 조회할 갯수(LIMIT 50)를 정하지만
            // 커서 페이지네이션은 시작 위치를 커서가 정하기 때문에 조회할 갯수만 정하면 됩니다.
            // PageRequest.of(0, 50)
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
