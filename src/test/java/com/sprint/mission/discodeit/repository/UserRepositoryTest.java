package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;

import org.hibernate.Hibernate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    UserRepository userRepository;
    @Autowired
    TestEntityManager em;

    // 사용자와 상태를 함께 저장하는 도우미 메서드
    private User saveUser(String username, String email) {
        User user = new User(username, email, "password123", null);
        new UserStatus(user, Instant.now());
        return userRepository.save(user);
    }

    private User saveUser(String username, String email, BinaryContent profile) {
        User user = new User(username, email, "password123", profile);
        new UserStatus(user, Instant.now());
        return userRepository.save(user);
    }

    @Test
    @DisplayName("이름으로 사용자 조회 성공 테스트")
    void findByUsernameSuccess() {
        // given
        User saved = saveUser("tester", "test@test.com");
        em.flush();
        em.clear();

        // when
        Optional<User> result = userRepository.findByUsername("tester");

        // then
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getEmail()).isEqualTo("test@test.com");
        assertThat(result.get().getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("이름으로 사용자 조회 실패 테스트 - 없는 이름")
    void findByUsernameFail() {
        // given
        saveUser("tester", "test@test.com");
        em.flush();
        em.clear();

        // when
        Optional<User> result = userRepository.findByUsername("unknown");

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("존재하는 이메일 확인 성공 테스트")
    void existsEmailSuccess() {
        // given
        saveUser("tester", "test@test.com");
        em.flush();
        em.clear();

        // when
        boolean result = userRepository.existsByEmail("test@test.com");

        // then
        assertTrue(result);
    }

    @Test
    @DisplayName("존재하는 이메일 확인 실패 테스트 - 없는 이메일")
    void existsEmailFail() {
        // given
        saveUser("tester", "test@test.com");
        em.flush();
        em.clear();

        // when
        boolean result = userRepository.existsByEmail("unknown@test.com");

        // then
        assertThat(result).isEqualTo(false);
    }

    @Test
    @DisplayName("존재하는 이메일 확인 성공 테스트")
    void existsUsernameSuccess() {
        // given
        saveUser("tester", "test@test.com");
        em.flush();
        em.clear();

        // when
        boolean result = userRepository.existsByUsername("tester");

        // then
        assertTrue(result);
    }

    @Test
    @DisplayName("존재하는 이메일 확인 실패 테스트 - 없는 이메일")
    void existsUsernameFail() {
        // given
        saveUser("tester", "test@test.com");
        em.flush();
        em.clear();

        // when
        boolean result = userRepository.existsByUsername("unknownTester");

        // then
        assertThat(result).isEqualTo(false);
    }

    @Test
    @DisplayName("프로필, 상태를 포함한 전체 사용자 조회 성공 테스트")
    void findAllWithProfileAndStatusSuccess() {
        // given
        BinaryContent profile = new BinaryContent("profile.png", 100L, "image/png");
        saveUser("withProfile", "with@test.com", profile);
        saveUser("noProfile", "no@test.com");
        em.flush();
        em.clear();

        // when
        List<User> result = userRepository.findAllWithProfileAndStatus();

        // then
        assertThat(result)
                .extracting(User::getUsername)
                .containsExactlyInAnyOrder("withProfile", "noProfile");
        assertThat(result).allSatisfy(user -> assertThat(user.getStatus()).isNotNull());

        User withProfile = result.stream()
                .filter(user -> user.getUsername().equals("withProfile"))
                .findFirst()
                .orElseThrow();
        assertThat(Hibernate.isInitialized(withProfile.getProfile())).isTrue();
        assertThat(withProfile.getProfile().getFileName()).isEqualTo("profile.png");
    }

    @Test
    @DisplayName("프로필, 상태를 포함한 전체 사용자 조회 - 사용자가 없으면 빈 리스트")
    void findAllWithProfileAndStatusEmpty() {
        // when
        List<User> result = userRepository.findAllWithProfileAndStatus();

        // then
        assertThat(result).isEmpty();
    }

}