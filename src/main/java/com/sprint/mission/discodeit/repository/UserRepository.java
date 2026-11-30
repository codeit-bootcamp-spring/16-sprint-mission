package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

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
}
