package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    // 응답에 profile, userStatus가 필요하므로 한 번의 join 쿼리로 함께 조회
    @EntityGraph(attributePaths = {"profile", "userStatus"})
    Optional<User> findByUsernameAndPassword(@NonNull String username, @NonNull String password);

    @EntityGraph(attributePaths = {"profile", "userStatus"})
    List<User> findAll();

    // 비공개 채널 생성 시 참여자 조회: 참여자마다 상태를 따로 조회하지 않도록 함께 가져옴
    @Override
    @EntityGraph(attributePaths = {"profile", "userStatus"})
    List<User> findAllById(Iterable<UUID> ids);

    boolean existsByUsernameOrEmail(String username, String email);

    boolean existsByUsernameAndIdNot(String username, UUID id);

    boolean existsByEmailAndIdNot(String email, UUID id);
}
