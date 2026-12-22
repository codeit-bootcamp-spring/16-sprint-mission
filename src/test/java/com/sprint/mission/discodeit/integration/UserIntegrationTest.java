package com.sprint.mission.discodeit.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.repository.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;

class UserIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("사용자 생성 성공: 프로필 이미지와 함께 저장된다")
    void create_success() throws Exception {
        UserCreateRequest request = new UserCreateRequest("woody", "woody@test.com", "password");
        MockMultipartFile profile =
                new MockMultipartFile("profile", "profile.png", "image/png", "image".getBytes());

        mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", request))
                        .file(profile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.username").value("woody"))
                .andExpect(jsonPath("$.profile.fileName").value("profile.png"))
                .andExpect(jsonPath("$.online").value(true));

        assertThat(userRepository.existsByUsername("woody")).isTrue();
    }

    @Test
    @DisplayName("사용자 생성 실패: 이메일이 중복되면 400을 반환한다")
    void create_duplicateEmail_fail() throws Exception {
        createUser("woody");
        UserCreateRequest request = new UserCreateRequest("buzz", "woody@test.com", "password");

        mockMvc.perform(multipart("/api/users").file(jsonPart("userCreateRequest", request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
                .andExpect(jsonPath("$.details.email").value("woody@test.com"));

        assertThat(userRepository.existsByUsername("buzz")).isFalse();
    }

    @Test
    @DisplayName("사용자 수정 성공: 변경된 정보가 저장된다")
    void update_success() throws Exception {
        UserDto user = createUser("woody");
        UserUpdateRequest request = new UserUpdateRequest("buzz", "buzz@test.com", null);

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", user.id())
                        .file(jsonPart("userUpdateRequest", request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("buzz"))
                .andExpect(jsonPath("$.email").value("buzz@test.com"));

        assertThat(userRepository.existsByUsername("buzz")).isTrue();
        assertThat(userRepository.existsByUsername("woody")).isFalse();
    }

    @Test
    @DisplayName("사용자 수정 실패: 존재하지 않는 사용자면 404를 반환한다")
    void update_notFound_fail() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest("buzz", null, null);

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", UUID.randomUUID())
                        .file(jsonPart("userUpdateRequest", request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("사용자 삭제 성공: 더 이상 조회되지 않는다")
    void delete_success() throws Exception {
        UserDto user = createUser("woody");

        mockMvc.perform(delete("/api/users/{userId}", user.id()))
                .andExpect(status().isNoContent());

        assertThat(userRepository.existsByUsername("woody")).isFalse();
    }

    @Test
    @DisplayName("사용자 삭제 실패: 존재하지 않는 사용자면 404를 반환한다")
    void delete_notFound_fail() throws Exception {
        mockMvc.perform(delete("/api/users/{userId}", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("사용자 목록 조회 성공: 모든 사용자를 반환한다")
    void findAll_success() throws Exception {
        createUser("woody");
        createUser("buzz");

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @DisplayName("사용자 목록 조회: 사용자가 없으면 빈 목록을 반환한다")
    void findAll_empty() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}