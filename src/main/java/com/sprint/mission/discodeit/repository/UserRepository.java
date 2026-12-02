package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    @Override
    @EntityGraph(attributePaths = {"status", "profile"})
    List<User> findAll();

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndIdNot(String username, UUID userId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, UUID userId);
}
