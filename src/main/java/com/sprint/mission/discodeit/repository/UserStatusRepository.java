package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.dto.userstatus.UserStatusDto;
import com.sprint.mission.discodeit.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface UserStatusRepository extends JpaRepository<UserStatus, UUID> {
    @Query("""
    SELECT new com.sprint.mission.discodeit.dto.userstatus.UserStatusDto(
        us.id,
        us.user.id, /* 외래 키를 사용해서 user의 ID를 불러옵니다. */
        us.lastActiveAt
    )
    FROM user_statuses us
    """)
    List<UserStatusDto> findAllDtos();
}
