package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserService userService;
    @MockitoBean
    UserStatusService userStatusService;

    // JSON을 multipart 요청의 한 조각으로 만드는 도우미 메서드
    private MockMultipartFile jsonPart(String name, String json) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("사용자 생성 성공 테스트 - 201")
    void createUserSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        MockMultipartFile request = jsonPart("userCreateRequest", """
                {"username": "tester", "email": "test@test.com", "password": "password123"}
                """);
        MockMultipartFile profile = new MockMultipartFile(
                "profile", "profile.png", MediaType.IMAGE_PNG_VALUE, "image".getBytes());
        when(userService.create(any(UserCreateRequest.class), any()))
                .thenReturn(new UserDto(userId, "tester", "test@test.com", null, true));

        // when, then
        mockMvc.perform(multipart("/api/users").file(request).file(profile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("tester"))
                .andExpect(jsonPath("$.email").value("test@test.com"))
                .andExpect(jsonPath("$.online").value(true))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    @DisplayName("사용자 생성 실패 테스트 - 입력값 검증 실패 400")
    void createUserFailByValidation() throws Exception {
        // given
        MockMultipartFile request = jsonPart("userCreateRequest", """
                {"username": "", "email": "not-an-email", "password": "password123"}
                """);

        // when, then
        mockMvc.perform(multipart("/api/users").file(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.details.username").exists())
                .andExpect(jsonPath("$.details.email").exists());

        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("사용자 생성 실패 테스트 - 이메일 중복 409")
    void createUserFailByDuplicateEmail() throws Exception {
        // given
        MockMultipartFile request = jsonPart("userCreateRequest", """
                {"username": "tester", "email": "used@test.com", "password": "password123"}
                """);
        when(userService.create(any(UserCreateRequest.class), any()))
                .thenThrow(new UserAlreadyExistsException("email", "used@test.com"));

        // when, then
        mockMvc.perform(multipart("/api/users").file(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
                .andExpect(jsonPath("$.exceptionType").value("UserAlreadyExistsException"))
                .andExpect(jsonPath("$.details.email").value("used@test.com"));
    }

    @Test
    @DisplayName("사용자 생성 실패 테스트 - 이름 중복 409")
    void createUserFailByDuplicateUsername() throws Exception {
        // given
        MockMultipartFile request = jsonPart("userCreateRequest", """
                {"username": "tester", "email": "test@test.com", "password": "password123"}
                """);
        when(userService.create(any(UserCreateRequest.class), any()))
                .thenThrow(new UserAlreadyExistsException("username", "tester"));

        // when, then
        mockMvc.perform(multipart("/api/users").file(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
                .andExpect(jsonPath("$.exceptionType").value("UserAlreadyExistsException"))
                .andExpect(jsonPath("$.details.username").value("tester"));
    }

    @Test
    @DisplayName("사용자 수정 성공 테스트 - 200")
    void updateUserSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        MockMultipartFile request = jsonPart("userUpdateRequest", """
                {"newUsername": "updateTester"}
                """);
        when(userService.update(eq(userId), any(UserUpdateRequest.class), any()))
                .thenReturn(new UserDto(userId, "updateTester", "test@test.com", null, true));

        // when, then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId).file(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("updateTester"));
    }

    @Test
    @DisplayName("사용자 목록 조회 성공 테스트 - 200")
    void findAllUsersSuccess() throws Exception {
        // given
        when(userService.findAll()).thenReturn(List.of(
                new UserDto(UUID.randomUUID(), "tester1", "test1@test.com", null, true),
                new UserDto(UUID.randomUUID(), "tester2", "test2@test.com", null, false)));

        // when, then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].username").value("tester1"))
                .andExpect(jsonPath("$[1].username").value("tester2"));
    }

    @Test
    @DisplayName("사용자 삭제 성공 테스트 - 204")
    void deleteUserSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        // when, then
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNoContent());

        verify(userService).delete(userId);
    }

    @Test
    @DisplayName("사용자 삭제 실패 테스트 - 해당 사용자가 없음 404")
    void deleteUserFailByNotFound() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        doThrow(new UserNotFoundException(userId)).when(userService).delete(userId);

        // when, then
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.details.userId").value(userId.toString()));
    }
}