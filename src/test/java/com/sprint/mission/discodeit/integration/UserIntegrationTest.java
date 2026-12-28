package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired EntityManager em;

    private User user() {
        User user = new User("tester", "tester@test.com", "password", null);
        new UserStatus(user, Instant.now());
        return users.saveAndFlush(user);
    }

    private MockMultipartFile json(String name, String json) {
        return new MockMultipartFile(name, "", "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile createRequest() {
        return json("userCreateRequest", """
                {"username":"tester","email":"tester@test.com","password":"password"}
                """);
    }

    @Test void createPersistsUserAndStatus() throws Exception {
        mvc.perform(multipart("/api/users").file(createRequest())).andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("tester"))
                .andExpect(jsonPath("$.password").doesNotExist());
        em.flush();
        em.clear();
        User saved = users.findByUsername("tester").orElseThrow();
        assertThat(saved.getEmail()).isEqualTo("tester@test.com");
        assertThat(saved.getStatus().getLastActiveAt()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test void createRejectsDuplicateWithoutSavingAnotherUser() throws Exception {
        user();
        mvc.perform(multipart("/api/users").file(createRequest())).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"));
        assertThat(users.count()).isEqualTo(1);
    }

    @Test void updatePersistsChangedUsernameAndPreservesEmail() throws Exception {
        UUID id = user().getId();
        mvc.perform(multipart(HttpMethod.PATCH, "/api/users/{id}", id)
                .file(json("userUpdateRequest", "{\"newUsername\":\"updated\"}")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("updated"));
        em.flush();
        em.clear();
        User saved = users.findById(id).orElseThrow();
        assertThat(saved.getUsername()).isEqualTo("updated");
        assertThat(saved.getEmail()).isEqualTo("tester@test.com");
    }

    @Test void updateMissingUserReturnsNotFound() throws Exception {
        mvc.perform(multipart(HttpMethod.PATCH, "/api/users/{id}", UUID.randomUUID())
                .file(json("userUpdateRequest", "{\"newUsername\":\"updated\"}")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        assertThat(users.count()).isZero();
    }

    @Test void deleteRemovesUserAndCascadesStatus() throws Exception {
        User user = user();
        UUID id = user.getId();
        UUID statusId = user.getStatus().getId();
        mvc.perform(delete("/api/users/{id}", id)).andExpect(status().isNoContent());
        em.flush();
        em.clear();
        assertThat(users.existsById(id)).isFalse();
        assertThat(em.find(UserStatus.class, statusId)).isNull();
    }

    @Test void deleteMissingUserReturnsNotFound() throws Exception {
        mvc.perform(delete("/api/users/{id}", UUID.randomUUID())).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test void listReturnsPersistedUsersWithOnlineState() throws Exception {
        User user = user();
        em.clear();
        mvc.perform(get("/api/users")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(user.getId().toString()))
                .andExpect(jsonPath("$[0].online").value(true));
    }

    @Test void listWithoutUsersReturnsEmptyArray() throws Exception {
        mvc.perform(get("/api/users")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }
}
