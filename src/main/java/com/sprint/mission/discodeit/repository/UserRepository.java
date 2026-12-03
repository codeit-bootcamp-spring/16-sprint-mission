package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByProfileId(UUID profileId);

    List<User> findAllByIdIn(List<UUID> ids);

    @EntityGraph(attributePaths = {"status", "profile"})
    Slice<User> findAllByCreatedAtLessThanOrderByCreatedAtDesc(Instant cursor, Pageable pageable);
}
