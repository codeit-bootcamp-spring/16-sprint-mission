package com.sprint.mission.discodeit.sprint7.integration;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.AfterTransaction;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.name=discodeit_integration")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private EntityManager em;
    @Autowired private UserRepository users;

    @AfterTransaction
    void verifyRollback() {
        assertThat(users.count()).isZero();
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    private User saveUser() {
        return users.saveAndFlush(new User("alice", "alice@example.com", "password123"));
    }

    private MockMultipartFile registration() {
        return new MockMultipartFile("userCreateRequest", "", APPLICATION_JSON.toString(), """
                {"username":"alice","email":"new@example.com","password":"password123"}
                """.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void createUserPersistsRegistration() throws Exception {
        var result = mvc.perform(multipart("/api/users").file(registration()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.password").doesNotHaveJsonPath())
                .andReturn();

        flushAndClear();
        var user = users.findAll().get(0);
        assertThat(user.getEmail()).isEqualTo("new@example.com");
        assertThat(result.getResponse().getHeader("Location")).endsWith("/" + user.getId());
    }

    @Test
    void duplicateUsernameLeavesOriginalUser() throws Exception {
        var id = saveUser().getId();
        mvc.perform(multipart("/api/users").file(registration()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
                .andExpect(jsonPath("$.details.field").value("username"));

        flushAndClear();
        assertThat(users.count()).isOne();
        assertThat(users.findById(id).orElseThrow().getEmail()).isEqualTo("alice@example.com");
    }

    @Test
    void updateUserPersistsNewName() throws Exception {
        var id = saveUser().getId();
        mvc.perform(patch("/api/users/{id}", id).contentType(APPLICATION_JSON)
                        .content("{\"username\":\"bob\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"));

        flushAndClear();
        assertThat(users.findById(id).orElseThrow().getUsername()).isEqualTo("bob");
    }

    @Test
    void updateMissingUserReturnsNotFound() throws Exception {
        mvc.perform(patch("/api/users/{id}", UUID.randomUUID()).contentType(APPLICATION_JSON)
                        .content("{\"username\":\"bob\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void listUsersReturnsSavedUser() throws Exception {
        var id = saveUser().getId();
        mvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].password").doesNotHaveJsonPath());
    }

    @Test
    void listUsersReturnsEmptyArrayWhenEmpty() throws Exception {
        mvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void deleteUserRemovesRow() throws Exception {
        var id = saveUser().getId();
        mvc.perform(delete("/api/users/{id}", id))
                .andExpect(status().isNoContent());

        flushAndClear();
        assertThat(users.existsById(id)).isFalse();
    }

    @Test
    void deleteMissingUserReturnsNotFound() throws Exception {
        mvc.perform(delete("/api/users/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"));
    }
}
