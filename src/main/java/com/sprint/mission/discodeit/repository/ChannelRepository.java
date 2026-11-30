package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.Channel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ChannelRepository extends JpaRepository<Channel, UUID> {
    // 사용하지 않는 파생 쿼리 메서드라도,
    // Spring은 애플리케이션 시작 시 쿼리 생성 및 검증을 수행하기 때문에 오류가 발생합니다.
    // List<Channel> findAllByUserId(UUID userId);

    @Query(value = """
        /* 사용자 ID를 사용하여, 모든 퍼블릭 채널과 사용자가 접근 가능한 모든 프라이빗 채널을 가져옵니다. */ 
        SELECT c.*
        FROM channels c
        WHERE c.type = 'PUBLIC'
            /* 프라이빗 채널은 read_statuses에 해당 채널과, 요청한 사용자의 참여관계가 존재할 때만 가져옵니다. */
            /* read_statuses는 사용자와 채널의 참여 관계를 나타내는 역할도 하기 때문입니다. */
           OR (c.type = 'PRIVATE' AND EXISTS ( /* EXISTS: 다음 조건을 만족하는 행이 하나라도 존재한다면 */
               SELECT 1 /* SELECT 1은 실제 컬럼의 값이 필요없기 때문에 사용합니다 */
               FROM read_statuses rs
               WHERE rs.channel_id = c.id
                 AND rs.user_id = :userId
           ))
        /* 프라이빗 채널을 퍼블릭 채널보다 먼저 조회되도록 정렬합니다. */
        ORDER BY CASE WHEN c.type = 'PRIVATE' THEN 0 ELSE 1 END
        """, nativeQuery = true)
    List<Channel> findVisibleChannelsByUserId(@Param("userId") UUID userId);
}
