package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Optional<User> findByUsername(String username);

    // 엔티티를 조회할 때, 지정한 연관관계의 엔티티도 함께 로딩하도록 설정
    @EntityGraph(attributePaths = {"profile", "userStatus"})
    List<User> findAllByIdIn(Collection<UUID> userIds);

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
