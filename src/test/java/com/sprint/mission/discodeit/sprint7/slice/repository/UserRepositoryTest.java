package com.sprint.mission.discodeit.sprint7.slice.repository;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false, properties = "spring.datasource.name=discodeit_repository")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@EnableJpaAuditing
class UserRepositoryTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private EntityManager entityManager;

    private User saveAlice() {
        return users.saveAndFlush(new User("Alice", "alice@example.com", "test-password"));
    }

    @Test
    void findByUsernameLoadsPersistedUserWithAuditDates() {
        var id = saveAlice().getId();
        entityManager.clear();

        var result = users.findByUsername("Alice").orElseThrow();

        assertEquals(id, result.getId());
        assertNotNull(result.getCreatedAt());
        assertNotNull(result.getUpdatedAt());
    }

    @Test
    void findByUsernameReturnsEmptyForUnknownName() {
        saveAlice();
        assertTrue(users.findByUsername("unknown").isEmpty());
    }

    @Test
    void usernameExistsRegardlessOfCase() {
        saveAlice();
        assertTrue(users.existsByUsernameIgnoreCase("aLiCe"));
    }

    @Test
    void usernameDoesNotExistForDifferentName() {
        saveAlice();
        assertFalse(users.existsByUsernameIgnoreCase("Bob"));
    }

    @Test
    void emailExistsRegardlessOfCase() {
        saveAlice();
        assertTrue(users.existsByEmailIgnoreCase("ALICE@EXAMPLE.COM"));
    }

    @Test
    void emailDoesNotExistForDifferentAddress() {
        saveAlice();
        assertFalse(users.existsByEmailIgnoreCase("bob@example.com"));
    }

    @Test
    void summariesIncludeOnlyRequestedUsersEvenWithoutProfileOrStatus() {
        var id = saveAlice().getId();
        users.saveAndFlush(new User("Bob", "bob@example.com", "test-password"));
        entityManager.clear();

        var results = users.findSummariesByIds(List.of(id));

        assertEquals(1, results.size());
        var summary = results.get(0);
        assertEquals(id, summary.getId());
        assertEquals("Alice", summary.getUsername());
        assertEquals("alice@example.com", summary.getEmail());
        assertNull(summary.getProfileId());
        assertNull(summary.getLastActiveAt());
    }

    @Test
    void summariesAreEmptyForUnknownIds() {
        saveAlice();
        assertTrue(users.findSummariesByIds(List.of(UUID.randomUUID())).isEmpty());
    }
}
