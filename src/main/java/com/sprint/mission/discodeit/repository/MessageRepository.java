package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Message;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    // 채널 ID를 기준으로 해당 채널의 모든 메시지를 조회한다.
    List<Message> findAllByChannel_Id(UUID channelId);

    // 채널 ID와 페이징 조건을 기준으로 메시지 목록을 조회한다.
    // 작성자, 사용자 상태, 프로필 정보를 함께 조회하여 N+1 문제를 방지한다.
    // 전체 메시지 개수는 조회하지 않고 다음 페이지의 존재 여부만 확인한다.
    @EntityGraph(attributePaths = {
            "author",
            "author.status",
            "author.profile"
    })
    Slice<Message> findAllByChannel_Id(
            UUID channelId, Pageable pageable
    );

    // 채널 ID와 복합 커서를 기준으로 다음 메시지 목록을 조회한다.
    // 생성 시각이 동일한 경우 메시지 ID를 비교하여 데이터 누락을 방지한다.
    // 작성자, 사용자 상태, 프로필 정보를 함께 조회하여 N+1 문제를 방지한다.
    @EntityGraph(attributePaths = {
            "author",
            "author.status",
            "author.profile"
    })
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
    Slice<Message> findAllByChannelIdWithCursor(
            @Param("channelId") UUID channelId,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            @Param("cursorId") UUID cursorId,
            Pageable pageable
    );

    // 날짜형 커서가 건너뛸 메시지만 조회한다. 같은 시각에서는 ID 내림차순으로 이어진다.
    @EntityGraph(attributePaths = {"author", "author.status", "author.profile"})
    @Query("""
            SELECT m
            FROM Message m
            WHERE m.channel.id = :channelId
              AND m.createdAt = :boundaryTime
              AND m.id < :lastId
            ORDER BY m.id DESC
            """)
    List<Message> findRemainingAtBoundary(
            @Param("channelId") UUID channelId,
            @Param("boundaryTime") Instant boundaryTime,
            @Param("lastId") UUID lastId
    );

    // 경계 시각의 메시지를 모두 포함한 뒤 더 오래된 메시지가 남았는지만 확인한다.
    boolean existsByChannel_IdAndCreatedAtLessThan(UUID channelId, Instant createdAt);

    // API v1.2의 날짜형 커서를 기준으로 메시지 목록을 조회한다.
    // 작성자, 사용자 상태, 프로필 정보를 함께 조회하여 N+1 문제를 방지한다.
    @EntityGraph(attributePaths = {
            "author",
            "author.status",
            "author.profile"
    })
    Slice<Message> findAllByChannel_IdAndCreatedAtLessThan(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    );

    // 채널 ID를 기준으로 해당 채널의 모든 메시지를 삭제한다.
    void deleteByChannel_Id(UUID channelId);

    // 여러 채널의 최근 메시지 생성 시각을 한 번에 조회한다.
    // MAX와 GROUP BY를 활용하여 채널별 반복 조회로 인한 N+1 문제를 방지한다.
    @Query("""
            SELECT m.channel.id, MAX(m.createdAt)
            FROM Message m
            WHERE m.channel.id IN :channelIds
            GROUP BY m.channel.id
            """)
    List<Object[]> findLastMessageAtByChannelIds(
            @Param("channelIds") List<UUID> channelIds
    );

    // 단일 채널의 최근 메시지 생성 시각을 조회한다.
    // 메시지가 존재하지 않으면 null을 반환한다.
    @Query("""
            SELECT MAX(m.createdAt)
            FROM Message m
            WHERE m.channel.id = :channelId
            """)
    Instant findLastMessageAtByChannelId(
            @Param("channelId") UUID channelId
    );
}
