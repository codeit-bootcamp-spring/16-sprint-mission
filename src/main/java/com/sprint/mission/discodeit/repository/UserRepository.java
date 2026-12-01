package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, UUID userId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID userId);
}
