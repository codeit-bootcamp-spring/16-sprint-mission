package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Optional<User> findByUsername(String username);

    @Query("""
        SELECT u
        FROM users u
        /* FETCH로 연관 엔티티 테이블의 행까지 가져옵니다 */
        LEFT JOIN FETCH u.profile 
        LEFT JOIN FETCH u.userStatus
        """)
    List<User> findAllWithProfileAndUserStatus();

    /* JpaRepository가 기본적으로 제공하는 메서드입니다
    User save(User user);
    Optional<User> findById(UUID id);
    List<User> findAll();
    boolean existsById(UUID id);
    void deleteById(UUID id);
     */
}
