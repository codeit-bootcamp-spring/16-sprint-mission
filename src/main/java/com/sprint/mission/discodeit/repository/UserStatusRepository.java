package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.UserStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserStatusRepository extends JpaRepository<UserStatus, UUID> {

    // 사용자 ID를 기준으로 사용자 상태를 단건 조회한다.
    Optional<UserStatus> findByUser_Id(UUID userId);

    // 사용자 ID를 기준으로 사용자 상태를 삭제한다.
    void deleteByUser_Id(UUID userId);
}
