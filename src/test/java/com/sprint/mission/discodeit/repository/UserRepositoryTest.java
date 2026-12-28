package com.sprint.mission.discodeit.repository;

import com.sprint.mission.discodeit.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@EnableJpaAuditing
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User user;
    private User otherUser;

    @BeforeEach
    void setUp() {
        user = userRepository.saveAndFlush(
                new User(
                        "testUser",
                        "password123",
                        "test@example.com"
                )
        );

        otherUser = userRepository.saveAndFlush(
                new User(
                        "otherUser",
                        "password123",
                        "other@example.com"
                )
        );
    }

    // ==================== 사용자 이름 조회 ====================

    @Test
    @DisplayName("존재하는 사용자 이름으로 사용자를 조회한다")
    void findByUsername_success() {
        // when
        Optional<User> result =
                userRepository.findByUsername("testUser");

        // then
        assertTrue(result.isPresent());
        assertEquals(user.getId(), result.get().getId());
        assertEquals("testUser", result.get().getUsername());
    }

    @Test
    @DisplayName("존재하지 않는 사용자 이름으로 조회하면 빈 Optional을 반환한다")
    void findByUsername_notFound() {
        // when
        Optional<User> result = userRepository.findByUsername("unknownUser");

        // then
        assertTrue(result.isEmpty());
    }

    // ==================== 사용자 이름 중복 확인 ====================

    @Test
    @DisplayName("존재하는 사용자 이름이면 true를 반환한다")
    void existsByUsername_true() {
        // when
        boolean result = userRepository.existsByUsername("testUser");

        // then
        assertTrue(result);
    }

    @Test
    @DisplayName("존재하지 않는 사용자 이름이면 false를 반환한다")
    void existsByUsername_false() {
        // when
        boolean result = userRepository.existsByUsername("unknownUser");

        // then
        assertFalse(result);
    }

    @Test
    @DisplayName("다른 사용자가 동일한 이름을 사용하면 true를 반환한다")
    void existsByUsernameAndIdNot_duplicate() {
        // when
        boolean result = userRepository.existsByUsernameAndIdNot(
                otherUser.getUsername(), user.getId());

        // then
        assertTrue(result);
    }

    @Test
    @DisplayName("자기 자신의 사용자 이름은 중복 확인에서 제외한다")
    void existsByUsernameAndIdNot_excludeSelf() {
        // when
        boolean result = userRepository.existsByUsernameAndIdNot(
                user.getUsername(), user.getId());

        // then
        assertFalse(result);
    }

    // ==================== 이메일 중복 확인 ====================

    @Test
    @DisplayName("존재하는 이메일이면 true를 반환한다")
    void existsByEmail_true() {
        // when
        boolean result = userRepository.existsByEmail("test@example.com");

        // then
        assertTrue(result);
    }

    @Test
    @DisplayName("존재하지 않는 이메일이면 false를 반환한다")
    void existsByEmail_false() {
        // when
        boolean result = userRepository.existsByEmail("unknown@example.com");

        // then
        assertFalse(result);
    }

    @Test
    @DisplayName("다른 사용자가 동일한 이메일을 사용하면 true를 반환한다")
    void existsByEmailAndIdNot_duplicate() {
        // when
        boolean result = userRepository.existsByEmailAndIdNot(
                otherUser.getEmail(), user.getId());

        // then
        assertTrue(result);
    }

    @Test
    @DisplayName("자기 자신의 이메일은 중복 확인에서 제외한다")
    void existsByEmailAndIdNot_excludeSelf() {
        // when
        boolean result = userRepository.existsByEmailAndIdNot(
                user.getEmail(), user.getId());

        // then
        assertFalse(result);
    }
}
