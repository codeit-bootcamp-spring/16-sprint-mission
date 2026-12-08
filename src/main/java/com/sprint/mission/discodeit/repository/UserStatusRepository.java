package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserStatusRepository extends JpaRepository<UserStatus, UUID> {

    // UserStatus.user.id가 전달받은 UUID와 같은 접속 상태를 조회합니다.
    Optional<UserStatus> findByUser_Id(UUID userId);
}
