package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 실제 Spring 컨텍스트와 H2 인메모리 DB를 사용해 사용자 API 전체 흐름을 검증합니다.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("사용자 API 통합 테스트")
class UserApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("사용자를 생성하면 DB에 저장되고 201과 사용자 JSON을 반환한다")
    void createUser_persistsAndReturnsCreated() throws Exception {
        mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", """
                                {"username":"mina","email":"mina@example.org","password":"secret"}
                                """)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value("mina"))
                .andExpect(jsonPath("$.email").value("mina@example.org"));

        assertThat(userRepository.existsByUsername("mina")).isTrue();
    }

    @Test
    @DisplayName("이미 존재하는 이메일로 사용자를 생성하면 409를 반환한다")
    void createUser_rejectsDuplicateEmail() throws Exception {
        // Given
        saveUser("mina", "mina@example.org");

        // When & Then
        mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", """
                                {"username":"june","email":"mina@example.org","password":"secret"}
                                """)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"));
    }

    @Test
    @DisplayName("사용자를 수정하면 DB에 반영되고 200과 수정된 JSON을 반환한다")
    void updateUser_updatesAndReturnsOk() throws Exception {
        // Given
        User saved = saveUser("mina", "mina@example.org");

        // When & Then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", saved.getId())
                        .file(jsonPart("userUpdateRequest", """
                                {"newUsername":"june"}
                                """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId().toString()))
                .andExpect(jsonPath("$.username").value("june"));

        assertThat(userRepository.findById(saved.getId()).orElseThrow().getUsername())
                .isEqualTo("june");
    }

    @Test
    @DisplayName("존재하지 않는 사용자를 수정하면 404를 반환한다")
    void updateUser_returnsNotFound() throws Exception {
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", missingId)
                        .file(jsonPart("userUpdateRequest", """
                                {"newUsername":"june"}
                                """)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("사용자를 삭제하면 DB에서 제거되고 204를 반환한다")
    void deleteUser_deletesAndReturnsNoContent() throws Exception {
        // Given
        User saved = saveUser("mina", "mina@example.org");

        // When & Then
        mockMvc.perform(delete("/api/users/{userId}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(userRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    @DisplayName("존재하지 않는 사용자를 삭제하면 404를 반환한다")
    void deleteUser_returnsNotFound() throws Exception {
        UUID missingId = UUID.randomUUID();

        mockMvc.perform(delete("/api/users/{userId}", missingId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("사용자 목록을 조회하면 저장된 모든 사용자를 반환한다")
    void findAllUsers_returnsSavedUsers() throws Exception {
        // Given
        saveUser("mina", "mina@example.org");
        saveUser("june", "june@example.org");

        // When & Then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("저장된 사용자가 없으면 빈 목록을 반환한다")
    void findAllUsers_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private User saveUser(String username, String email) {
        return userRepository.saveAndFlush(new User(username, email, "hash", null));
    }

    private MockMultipartFile jsonPart(String name, String json) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));
    }
}
