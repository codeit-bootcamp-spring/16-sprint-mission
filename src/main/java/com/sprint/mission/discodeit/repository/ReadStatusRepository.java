package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.ReadStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadStatusRepository extends JpaRepository<ReadStatus, UUID> {

    // 채널 ID를 기준으로 해당 채널의 모든 읽기 상태를 조회한다.
    List<ReadStatus> findAllByChannel_Id(UUID channelId);

    // 사용자 ID를 기준으로 해당 사용자의 모든 읽기 상태를 조회한다.
    List<ReadStatus> findAllByUser_Id(UUID userId);

    // 사용자 ID와 채널 ID를 기준으로 읽기 상태를 단건 조회한다.
    Optional<ReadStatus> findByUser_IdAndChannel_Id(UUID userId, UUID channelId);

    // 채널 ID를 기준으로 해당 채널의 모든 읽기 상태를 삭제한다.
    void deleteByChannel_Id(UUID channelId);

    // 사용자 ID를 기준으로 해당 사용자의 모든 읽기 상태를 삭제한다.
    void deleteByUser_Id(UUID userId);

    // 사용자 ID와 채널 ID를 기준으로 읽기 상태를 삭제한다.
    void deleteByUser_IdAndChannel_Id(UUID userId, UUID channelId);

    // 사용자별 읽기 상태와 연관된 채널 정보를 함께 조회한다.
    // Fetch Join을 활용하여 채널의 지연 로딩으로 인한 N+1 문제를 방지한다.
    @Query("""
            SELECT rs
            FROM ReadStatus rs
            JOIN FETCH rs.channel
            WHERE rs.user.id = :userId
            """)
    List<ReadStatus> findAllByUserIdWithChannel(
            @Param("userId") UUID userId
    );

    // 여러 채널의 읽기 상태와 참여자 정보를 한 번에 조회한다.
    // 참여자의 프로필과 사용자 상태도 함께 조회하여 N+1 문제를 방지한다.
    @Query("""
            SELECT rs
            FROM ReadStatus rs
            JOIN FETCH rs.user u
            LEFT JOIN FETCH u.profile
            LEFT JOIN FETCH u.status
            WHERE rs.channel.id IN :channelIds
            """)
    List<ReadStatus> findAllByChannelIdsWithUser(
            @Param("channelIds") List<UUID> channelIds
    );
}
