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
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase.Replace;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@EnableJpaAuditing
@ActiveProfiles("test")
// application-test.yaml의 H2 설정이 기본 임베디드 DB로 교체되지 않게 한다.
@AutoConfigureTestDatabase(replace = Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private TestEntityManager em;

    @Test
    @DisplayName("findByUsername 성공: 이름이 일치하는 사용자를 조회한다")
    void findByUsername_success() {
        // given
        saveUser("woody", null);
        flushAndClear();

        // when
        Optional<User> result = userRepository.findByUsername("woody");

        // then
        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("woody@test.com");
        assertThat(result.get().getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("findByUsername 실패: 일치하는 사용자가 없으면 빈 값을 반환한다")
    void findByUsername_notFound() {
        // given
        saveUser("woody", null);
        flushAndClear();

        // when & then
        assertThat(userRepository.findByUsername("buzz")).isEmpty();
    }

    @Test
    @DisplayName("existsByEmail, existsByUsername 성공: 이미 사용 중이면 true를 반환한다")
    void exists_true() {
        // given
        saveUser("woody", null);
        flushAndClear();

        // when & then
        assertThat(userRepository.existsByEmail("woody@test.com")).isTrue();
        assertThat(userRepository.existsByUsername("woody")).isTrue();
    }

    @Test
    @DisplayName("existsByEmail, existsByUsername 실패: 사용 중이 아니면 false를 반환한다")
    void exists_false() {
        assertThat(userRepository.existsByEmail("woody@test.com")).isFalse();
        assertThat(userRepository.existsByUsername("woody")).isFalse();
    }

    @Test
    @DisplayName("findAllWithProfileAndStatus 성공: 프로필과 상태를 함께 조회한다")
    void findAllWithProfileAndStatus_success() {
        // given
        saveUser("woody", new BinaryContent("profile.png", 10L, "image/png"));
        saveUser("buzz", null);
        flushAndClear();

        // when
        List<User> result = userRepository.findAllWithProfileAndStatus();

        // then
        assertThat(result).extracting(User::getUsername).containsExactlyInAnyOrder("woody", "buzz");
        assertThat(result).allSatisfy(user -> {
            assertThat(Hibernate.isInitialized(user.getProfile())).isTrue();
            assertThat(Hibernate.isInitialized(user.getStatus())).isTrue();
        });
    }

    @Test
    @DisplayName("findAllWithProfileAndStatus 실패: 상태가 없는 사용자는 조회되지 않는다")
    void findAllWithProfileAndStatus_withoutStatus() {
        // given
        em.persist(new User("woody", "woody@test.com", "password", null));
        flushAndClear();

        // when & then
        assertThat(userRepository.findAllWithProfileAndStatus()).isEmpty();
    }

    private void saveUser(String username, BinaryContent profile) {
        User user = new User(username, username + "@test.com", "password", profile);
        new UserStatus(user, Instant.now());
        em.persist(user);
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}