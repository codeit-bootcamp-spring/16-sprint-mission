package com.sprint.mission.discodeit.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@EnableJpaAuditing
@ActiveProfiles("test")
class UserRepositoryTest {

  @Autowired
  private UserRepository userRepository;
  @Autowired
  private TestEntityManager entityManager;

  @Test
  @DisplayName("이름으로 사용자 조회 성공")
  void findByUsername_success() {
    // given
    saveUser("jiseop", null);

    // when
    Optional<User> result = userRepository.findByUsername("jiseop");

    // then
    assertThat(result).isPresent();
    assertThat(result.get().getEmail()).isEqualTo("jiseop@test.com");
    assertThat(result.get().getCreatedAt()).isNotNull(); // JPA Auditing 동작 확인
  }

  @Test
  @DisplayName("이름으로 사용자 조회 실패 - 없는 이름이면 비어 있다")
  void findByUsername_fail() {
    // when
    Optional<User> result = userRepository.findByUsername("nobody");

    // then
    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("이메일 존재 여부 확인 - 있으면 true, 없으면 false")
  void existsByEmail() {
    // given
    saveUser("jiseop", null);

    // when & then
    assertThat(userRepository.existsByEmail("jiseop@test.com")).isTrue();
    assertThat(userRepository.existsByEmail("nobody@test.com")).isFalse();
  }

  @Test
  @DisplayName("이름 존재 여부 확인 - 있으면 true, 없으면 false")
  void existsByUsername() {
    // given
    saveUser("jiseop", null);

    // when & then
    assertThat(userRepository.existsByUsername("jiseop")).isTrue();
    assertThat(userRepository.existsByUsername("nobody")).isFalse();
  }

  @Test
  @DisplayName("전체 사용자 조회 성공 - 프로필과 상태를 한 번에 가져온다")
  void findAllWithProfileAndStatus_success() {
    // given
    saveUser("user1", new BinaryContent("profile.png", 10L, "image/png"));
    saveUser("user2", null);

    // when
    List<User> result = userRepository.findAllWithProfileAndStatus();

    // then
    assertThat(result).extracting(User::getUsername)
        .containsExactlyInAnyOrder("user1", "user2");
    assertThat(result).allSatisfy(user -> {
      assertThat(Hibernate.isInitialized(user.getProfile())).isTrue();
      assertThat(Hibernate.isInitialized(user.getStatus())).isTrue();
    });
  }

  @Test
  @DisplayName("전체 사용자 조회 - 저장된 사용자가 없으면 빈 목록을 반환한다")
  void findAllWithProfileAndStatus_empty() {
    // when
    List<User> result = userRepository.findAllWithProfileAndStatus();

    // then
    assertThat(result).isEmpty();
  }

  private void saveUser(String username, BinaryContent profile) {
    User user = new User(username, username + "@test.com", "password", profile);
    new UserStatus(user, Instant.now());
    userRepository.save(user);
    entityManager.flush(); // INSERT 쿼리를 DB로 보낸다
    entityManager.clear(); // 1차 캐시를 비워서, 조회할 때 실제로 DB에서 읽게 한다
  }
}
