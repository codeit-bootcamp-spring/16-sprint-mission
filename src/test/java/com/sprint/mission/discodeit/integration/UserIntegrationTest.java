package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.entity.User;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("사용자 생성 성공 - 프로필과 함께 DB에 저장된다")
    void createUserSuccess() throws Exception {
        // given
        MockMultipartFile request = jsonPart("userCreateRequest", """
                {"username": "tester", "email": "test@test.com", "password": "password123"}
                """);
        MockMultipartFile profile = new MockMultipartFile(
                "profile", "profile.png", MediaType.IMAGE_PNG_VALUE, "image".getBytes());

        // when
        mockMvc.perform(multipart("/api/users").file(request).file(profile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.username").value("tester"))
                .andExpect(jsonPath("$.profile.fileName").value("profile.png"))
                .andExpect(jsonPath("$.online").value(true));

        // then
        flushAndClear();
        User saved = userRepository.findByUsername("tester").orElseThrow();
        assertThat(saved.getEmail()).isEqualTo("test@test.com");
        assertThat(saved.getStatus()).isNotNull();
        assertThat(saved.getProfile().getFileName()).isEqualTo("profile.png");
    }

    @Test
    @DisplayName("사용자 생성 실패 - 이미 존재하는 이메일 409")
    void createUserFailByDuplicateEmail() throws Exception {
        // given
        saveUser("tester", "used@test.com");
        flushAndClear();
        MockMultipartFile request = jsonPart("userCreateRequest", """
                {"username": "newTester", "email": "used@test.com", "password": "password123"}
                """);

        // when
        mockMvc.perform(multipart("/api/users").file(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
                .andExpect(jsonPath("$.details.email").value("used@test.com"));

        // then
        assertThat(userRepository.existsByUsername("newTester")).isFalse();
    }

    @Test
    @DisplayName("사용자 수정 성공 - 변경한 값이 DB에 반영된다")
    void updateUserSuccess() throws Exception {
        // given
        UUID userId = saveUser("tester", "test@test.com").getId();
        flushAndClear();
        MockMultipartFile request = jsonPart("userUpdateRequest", """
                {"newUsername": "updateTester", "newEmail": "update@test.com"}
                """);

        // when
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId).file(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("updateTester"))
                .andExpect(jsonPath("$.email").value("update@test.com"));

        // then
        flushAndClear();
        User updated = userRepository.findById(userId).orElseThrow();
        assertThat(updated.getUsername()).isEqualTo("updateTester");
        assertThat(updated.getEmail()).isEqualTo("update@test.com");
    }

    @Test
    @DisplayName("사용자 수정 실패 - 존재하지 않는 사용자 404")
    void updateUserFailByNotFound() throws Exception {
        // given
        MockMultipartFile request = jsonPart("userUpdateRequest", """
                {"newUsername": "updateTester"}
                """);

        // when, then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", UUID.randomUUID())
                        .file(request))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("사용자 삭제 성공 - DB에서 삭제된다")
    void deleteUserSuccess() throws Exception {
        // given
        UUID userId = saveUser("tester", "test@test.com").getId();
        flushAndClear();

        // when
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNoContent());

        // then
        flushAndClear();
        assertThat(userRepository.findById(userId)).isEmpty();
    }

    @Test
    @DisplayName("사용자 삭제 실패 - 존재하지 않는 사용자 404")
    void deleteUserFailByNotFound() throws Exception {
        // when, then
        mockMvc.perform(delete("/api/users/{userId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("사용자 목록 조회 성공 - 저장된 사용자가 모두 조회된다")
    void findAllUsersSuccess() throws Exception {
        // given
        saveUser("tester1", "test1@test.com");
        saveUser("tester2", "test2@test.com");
        flushAndClear();

        // when, then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", containsInAnyOrder("tester1", "tester2")));
    }

    @Test
    @DisplayName("사용자 목록 조회 성공 - 사용자가 없으면 빈 목록")
    void findAllUsersEmpty() throws Exception {
        // when, then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}