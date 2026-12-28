package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageRepository
        extends JpaRepository<Message, UUID> {

    // 첫 페이지 조회
    Slice<Message> findByChannel_Id(
            UUID channelId,
            Pageable pageable
    );

    // 기존 시각 커서 메서드와의 호환성 유지
    Slice<Message> findByChannel_IdAndCreatedAtLessThan(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    );

    Slice<Message> findByChannel_IdAndCreatedAtGreaterThan(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    );

    // 내림차순 복합 커서
    @Query("""
            SELECT m
            FROM Message m
            WHERE m.channel.id = :channelId
              AND (
                    m.createdAt < :cursorCreatedAt
                    OR (
                        m.createdAt = :cursorCreatedAt
                        AND m.id < :cursorId
                    )
              )
            """)
    Slice<Message> findNextPageDesc(
            @Param("channelId") UUID channelId,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            Pageable pageable
    );

    // 오름차순 복합 커서
    @Query("""
            SELECT m
            FROM Message m
            WHERE m.channel.id = :channelId
              AND (
                    m.createdAt > :cursorCreatedAt
                    OR (
                        m.createdAt = :cursorCreatedAt
                        AND m.id > :cursorId
                    )
              )
            """)
    Slice<Message> findNextPageAsc(
            @Param("channelId") UUID channelId,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            Pageable pageable
    );

    // 페이징 완료 후 연관 엔티티 일괄 조회
    @EntityGraph(attributePaths = {
            "author",
            "author.status",
            "author.profile",
            "attachments"
    })
    @Query("""
            SELECT DISTINCT m
            FROM Message m
            WHERE m.id IN :ids
            """)
    List<Message> findAllWithDetailsByIdIn(
            @Param("ids") Collection<UUID> ids
    );

    @Override
    @EntityGraph(attributePaths = {
            "author",
            "author.status",
            "author.profile",
            "attachments"
    })
    Optional<Message> findById(UUID id);

    // 채널 삭제 시 첨부파일까지 조회
    @Query("""
            SELECT DISTINCT m
            FROM Message m
            LEFT JOIN FETCH m.attachments
            WHERE m.channel.id = :channelId
            """)
    List<Message> findAllForDeletionByChannelId(
            @Param("channelId") UUID channelId
    );

    // 채널별 마지막 메시지 시간 일괄 조회
    @Query("""
            SELECT m.channel.id, MAX(m.createdAt)
            FROM Message m
            WHERE m.channel.id IN :channelIds
            GROUP BY m.channel.id
            """)
    List<Object[]> findLastMessageTimesByChannelIds(
            @Param("channelIds") Collection<UUID> channelIds
    );
}