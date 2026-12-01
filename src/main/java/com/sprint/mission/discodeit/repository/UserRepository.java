package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsernameAndPassword(@NonNull String username, @NonNull String password);

    boolean existsByUsernameOrEmail(String username, String email);

    boolean existsByUsernameAndIdNot(String username, UUID id);

    boolean existsByEmailAndIdNot(String email, UUID id);
}
