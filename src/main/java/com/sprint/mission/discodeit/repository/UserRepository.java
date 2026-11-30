package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    // 사용자 이름으로 사용자를 단건 조회한다.
    Optional<User> findByUsername(String username);
}
