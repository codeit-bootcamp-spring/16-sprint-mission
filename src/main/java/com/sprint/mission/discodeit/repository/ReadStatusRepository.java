package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.ReadStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ReadStatusRepository extends JpaRepository<ReadStatus, UUID> {
    // 채널 응답의 participants용: 여러 채널의 참여자를 유저(프로필, 상태 포함)와 함께 한 번에 조회
    @Query("""
            SELECT rs FROM ReadStatus rs
            JOIN FETCH rs.user u
            LEFT JOIN FETCH u.profile
            LEFT JOIN FETCH u.userStatus
            WHERE rs.channel.id IN :channelIds
            """)
    List<ReadStatus> findAllWithUserByChannelIdIn(@Param("channelIds") Collection<UUID> channelIds);

    List<ReadStatus> findAllByUserId(UUID userId);

    boolean existsByUserIdAndChannelId(UUID userId, UUID channelId);

}
