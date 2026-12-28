package com.sprint.mission.discodeit.integration;

import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.UserRepository;

import jakarta.persistence.EntityManager;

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

import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("사용자 생성 성공 및 데이터베이스 저장 확인")
    void createUserSuccess() throws Exception {
        // given
        UserCreateRequest request = UserCreateRequest.builder()
                .username("user1234")
                .email("user1234@example.com")
                .password("1234")
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "userCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when
        mockMvc.perform(multipart("/api/users")
                        .file(requestPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("user1234"))
                .andExpect(jsonPath("$.email").value("user1234@example.com"));

        // then
        entityManager.flush();
        entityManager.clear();

        User savedUser = userRepository.findByUsername("user1234")
                .orElseThrow();

        assertNotNull(savedUser.getId());
        assertEquals("user1234", savedUser.getUsername());
        assertEquals("user1234@example.com", savedUser.getEmail());
    }

    @Test
    @DisplayName("중복된 사용자 이름으로 사용자 생성 실패")
    void createUserFail() throws Exception {
        // given
        userRepository.saveAndFlush(
                new User("user1234", "1234", "user1234@example.com")
        );

        UserCreateRequest request = UserCreateRequest.builder()
                .username("user1234")
                .email("other@example.com")
                .password("5678")
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "userCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when
        mockMvc.perform(multipart("/api/users")
                        .file(requestPart))
                .andExpect(status().is4xxClientError());

        // then
        assertFalse(userRepository.existsByEmail("other@example.com"));
    }

    @Test
    @DisplayName("사용자 수정 성공 및 데이터베이스 반영 확인")
    void updateUserSuccess() throws Exception {
        // given
        User user = userRepository.saveAndFlush(
                new User("user1234", "1234", "user1234@example.com")
        );

        UUID userId = user.getId();

        UserUpdateRequest request = UserUpdateRequest.builder()
                .newUsername("newUser1234")
                .newEmail("newUser1234@example.com")
                .newPassword("5678")
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "userUpdateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
                        .file(requestPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("newUser1234"))
                .andExpect(jsonPath("$.email").value("newUser1234@example.com"));

        // then
        entityManager.flush();
        entityManager.clear();

        User updatedUser = userRepository.findById(userId)
                .orElseThrow();

        assertEquals("newUser1234", updatedUser.getUsername());
        assertEquals("newUser1234@example.com", updatedUser.getEmail());
    }

    @Test
    @DisplayName("존재하지 않는 사용자 수정 실패")
    void updateUserFail() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        UserUpdateRequest request = UserUpdateRequest.builder()
                .newUsername("newUser1234")
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "userUpdateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when & then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
                        .file(requestPart))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("사용자 삭제 성공 및 데이터베이스 삭제 확인")
    void deleteUserSuccess() throws Exception {
        // given
        User user = userRepository.saveAndFlush(
                new User("user1234", "1234", "user1234@example.com")
        );

        UUID userId = user.getId();

        // when
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNoContent());

        // then
        entityManager.flush();
        entityManager.clear();

        assertFalse(userRepository.existsById(userId));
    }

    @Test
    @DisplayName("존재하지 않는 사용자 삭제 실패")
    void deleteUserFail() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        // when & then
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("사용자 목록 조회 성공")
    void findAllUsersSuccess() throws Exception {
        // given
        User user = userRepository.saveAndFlush(
                new User("user1234", "1234", "user1234@example.com")
        );

        // when & then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(user.getId().toString()))
                .andExpect(jsonPath("$[0].username").value("user1234"))
                .andExpect(jsonPath("$[0].email").value("user1234@example.com"));
    }

    @Test
    @DisplayName("사용자가 없으면 빈 목록 반환")
    void findAllUsersEmpty() throws Exception {
        // when & then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
