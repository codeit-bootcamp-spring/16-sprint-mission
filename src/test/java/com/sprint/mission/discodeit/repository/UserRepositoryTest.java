package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
@ActiveProfiles("test")
@EnableJpaAuditing(modifyOnCreate = false)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Test
    @DisplayName("username이 일치하는 유저를 프로필, 상태와 함께 쿼리 한 번으로 조회")
    void find_by_username_success_test() {
        // given
        User user = saveUser("user1", "user1@example.com");
        saveUser("user2", "user2@example.com");
        Statistics statistics = startCountingQueries();

        // when
        User result = userRepository.findByUsername("user1").orElseThrow();

        // then
        assertEquals(user.getId(), result.getId());
        assertNotNull(result.getCreatedAt());
        assertEquals("user1.png", result.getProfile().getFileName());
        assertNotNull(result.getUserStatus().getLastActiveAt());
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    @DisplayName("username이 일치하는 유저가 없을 경우 빈 결과 반환")
    void find_by_username_not_found_test() {
        // given
        saveUser("user1", "user1@example.com");

        // when
        Optional<User> result = userRepository.findByUsername("none");

        // then
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("모든 유저를 프로필, 상태와 함께 쿼리 한 번으로 조회")
    void find_all_success_test() {
        // given
        User user1 = saveUser("user1", "user1@example.com");
        User user2 = saveUser("user2", "user2@example.com");
        Statistics statistics = startCountingQueries();

        // when
        List<User> result = userRepository.findAll();

        // then
        assertSameIds(List.of(user1, user2), result);
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    @DisplayName("저장된 유저가 없을 경우 빈 목록 반환")
    void find_all_empty_test() {
        assertTrue(userRepository.findAll().isEmpty());
    }

    @Test
    @DisplayName("id 목록에 해당하는 유저를 프로필, 상태와 함께 쿼리 한 번으로 조회")
    void find_all_by_id_success_test() {
        // given
        User user1 = saveUser("user1", "user1@example.com");
        User user2 = saveUser("user2", "user2@example.com");
        saveUser("user3", "user3@example.com");
        Statistics statistics = startCountingQueries();

        // when
        List<User> result = userRepository.findAllById(List.of(user1.getId(), user2.getId()));

        // then
        assertSameIds(List.of(user1, user2), result);
        assertEquals(1, statistics.getPrepareStatementCount());
    }

    @Test
    @DisplayName("id 목록에 존재하지 않는 유저가 있을 경우 존재하는 유저만 조회")
    void find_all_by_id_missing_test() {
        // given
        User user = saveUser("user1", "user1@example.com");

        // when
        List<User> result = userRepository.findAllById(List.of(user.getId(), UUID.randomUUID()));

        // then
        assertSameIds(List.of(user), result);
    }

    @Test
    @DisplayName("username과 email 중 하나라도 사용 중이면 true 반환")
    void exists_by_username_or_email_true_test() {
        // given
        saveUser("user1", "user1@example.com");

        // when, then
        assertTrue(userRepository.existsByUsernameOrEmail("user1", "new@example.com"));
        assertTrue(userRepository.existsByUsernameOrEmail("new", "user1@example.com"));
    }

    @Test
    @DisplayName("username과 email 모두 사용 중이 아니면 false 반환")
    void exists_by_username_or_email_false_test() {
        // given
        saveUser("user1", "user1@example.com");

        // when, then
        assertFalse(userRepository.existsByUsernameOrEmail("new", "new@example.com"));
    }

    @Test
    @DisplayName("다른 유저가 사용 중인 username이면 true 반환")
    void exists_by_username_and_id_not_true_test() {
        // given
        saveUser("user1", "user1@example.com");
        User user2 = saveUser("user2", "user2@example.com");

        // when, then
        assertTrue(userRepository.existsByUsernameAndIdNot("user1", user2.getId()));
    }

    @Test
    @DisplayName("자신만 사용 중인 username이면 false 반환")
    void exists_by_username_and_id_not_false_test() {
        // given
        User user = saveUser("user1", "user1@example.com");

        // when, then
        assertFalse(userRepository.existsByUsernameAndIdNot("user1", user.getId()));
    }

    @Test
    @DisplayName("다른 유저가 사용 중인 email이면 true 반환")
    void exists_by_email_and_id_not_true_test() {
        // given
        saveUser("user1", "user1@example.com");
        User user2 = saveUser("user2", "user2@example.com");

        // when, then
        assertTrue(userRepository.existsByEmailAndIdNot("user1@example.com", user2.getId()));
    }

    @Test
    @DisplayName("자신만 사용 중인 email이면 false 반환")
    void exists_by_email_and_id_not_false_test() {
        // given
        User user = saveUser("user1", "user1@example.com");

        // when, then
        assertFalse(userRepository.existsByEmailAndIdNot("user1@example.com", user.getId()));
    }

    private User saveUser(String username, String email) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword("password1!");
        user.setProfile(new BinaryContent(username + ".png", 1L, "image/png"));
        user.addUserStatus(new UserStatus());
        return entityManager.persist(user);
    }

    // 준비한 데이터를 DB에 반영하고 메모리에서 비운 뒤, 이후 실행되는 쿼리만 센다
    private Statistics startCountingQueries() {
        entityManager.flush();
        entityManager.clear();
        Statistics statistics = entityManager.getEntityManager().getEntityManagerFactory()
                .unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        return statistics;
    }

    // 정렬을 지정하지 않은 쿼리라 순서는 비교하지 않는다
    private void assertSameIds(List<User> expected, List<User> actual) {
        assertEquals(expected.stream().map(User::getId).sorted().toList(),
                actual.stream().map(User::getId).sorted().toList());
    }
}
