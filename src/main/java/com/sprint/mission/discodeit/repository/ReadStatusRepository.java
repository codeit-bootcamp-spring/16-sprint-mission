package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.ReadStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReadStatusRepository extends JpaRepository<ReadStatus, UUID> {
    ReadStatus save(ReadStatus readStatus);
    Optional<ReadStatus> findById(UUID readStatusId);
    List<ReadStatus> findAll();
    List<ReadStatus> findAllByUserId(UUID userId);
    List<ReadStatus> findAllByChannelId(UUID channelId);
    boolean existsById(UUID readStatusId);
    void deleteById(UUID id);
    boolean existsByUserIdAndChannelId(UUID userId, UUID channelId);
    Optional<ReadStatus> findFirstByChannelIdOrderByLastReadAtDesc(UUID channelId);

    @Query(value = """
        /* 채널의 ID들을 받아 read_statuses에서 사용자들을 찾습니다 */
        SELECT rs.channel_id, rs.user_id
        FROM read_statuses rs
        WHERE rs.channel_id IN (:channelIds)
        """, nativeQuery = true)
    List<Object[]> findParticipantsByChannelIds(@Param("channelIds") List<UUID> channelIds);
}
