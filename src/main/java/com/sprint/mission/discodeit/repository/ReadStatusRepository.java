package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto;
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

    /*
    현재 ReadStatus 엔티티는 User와 Channel을 ManyToOne으로 연결하는 연관관계를 가지고있습니다.
    ManyToOne은 기본적으로 즉시 로딩(Eager)입니다. 때문에 연관 엔티티인 User와 Channel을 가져올 수 있습니다.
    기존 ReadStatusRepository에 findAllByUserId()는 연관 엔티티인 User와 Channel을 가져옵니다.
    하지만 ReadStatusDto를 생성하는데에는 id, userId, channelId, lastReadAt 이기 때문에,
    연관 엔티티를 통째로 가져올 필요가 없습니다. 그저 ReadStatusDto에 필요한 데이터만 가져오면 됩니다.
     */
    // @EntityGraph 대신에, DTO Projection 방식을 사용합니다.
    // DTO Projection 방식은 @EntityGraph 와는 다르게,
    // JPA에서 조회 대상 엔티티와, 연관 엔티티 전체를 불러오지않고,
    // 필요한 데이터만 DB에서 조회하여 DTO로 직접 반환하는 방식입니다.
    // JPQL의 SELECT new를 사용하면, 엔티티 객체 대신 조회된 데이터를 사용하여,
    // DTO 객체를 직접 생성할 수 있습니다.
    @Query("""
    SELECT new com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto(
        rs.id,
        rs.user.id,
        rs.channel.id,
        rs.lastReadAt
    )
    FROM read_statuses rs
    WHERE rs.user.id = :userId
    """)
    List<ReadStatusDto> findAllDtosByUserId(
            @Param("userId") UUID userId
    );
}
