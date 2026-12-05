package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    // 사용자 이름으로 사용자를 단건 조회한다.
    Optional<User> findByUsername(String username);

    // 사용자 이름의 중복 여부를 확인한다.
    boolean existsByUsername(String username);

    // 이메일의 중복 여부를 확인한다.
    boolean existsByEmail(String email);

    // 본인을 제외한 사용자 이름의 중복 여부를 확인한다.
    boolean existsByUsernameAndIdNot(String username, UUID id);

    // 본인을 제외한 이메일의 중복 여부를 확인한다.
    boolean existsByEmailAndIdNot(String email, UUID id);

    // Fetch Join을 통해 사용자와 프로필 및 사용자 상태를
    // 함께 조회하여 N+1 문제를 방지한다.
    @Query("""
            SELECT u
            FROM User u
            LEFT JOIN FETCH u.profile
            LEFT JOIN FETCH u.status
            """)
    List<User> findAllWithProfileAndStatus();
}
