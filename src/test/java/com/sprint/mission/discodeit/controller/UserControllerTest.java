package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.data.UserStatusDto;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.exception.ErrorCodeStatusMapper;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(UserController.class)
@Import({ErrorCodeStatusMapper.class})
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private UserStatusService userStatusService;

    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("사용자 생성 성공: 201과 생성된 사용자를 반환한다")
    void create_success() throws Exception {
        // given
        UserCreateRequest request = new UserCreateRequest("woody", "woody@test.com", "password");
        MockMultipartFile profile =
                new MockMultipartFile("profile", "profile.png", "image/png", "image".getBytes());
        given(userService.create(eq(request), any()))
                .willReturn(new UserDto(userId, "woody", "woody@test.com", null, true));

        // when & then
        mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", request))
                        .file(profile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("woody"))
                .andExpect(jsonPath("$.email").value("woody@test.com"))
                .andExpect(jsonPath("$.online").value(true));
    }

    @Test
    @DisplayName("사용자 생성 실패: 유효하지 않은 요청이면 400과 필드별 오류를 반환한다")
    void create_invalidRequest_fail() throws Exception {
        // given
        UserCreateRequest request = new UserCreateRequest("", "not-an-email", "password");

        // when & then
        mockMvc.perform(multipart("/api/users").file(jsonPart("userCreateRequest", request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
                .andExpect(jsonPath("$.details.username").value("사용자 이름은 필수입니다."))
                .andExpect(jsonPath("$.details.email").value("이메일 형식이 올바르지 않습니다."));
        then(userService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("사용자 생성 실패: 중복된 사용자면 400을 반환한다")
    void create_duplicate_fail() throws Exception {
        // given
        UserCreateRequest request = new UserCreateRequest("woody", "woody@test.com", "password");
        given(userService.create(any(), any()))
                .willThrow(UserAlreadyExistsException.withEmail("woody@test.com"));

        // when & then
        mockMvc.perform(multipart("/api/users").file(jsonPart("userCreateRequest", request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
                .andExpect(jsonPath("$.exceptionType").value("UserAlreadyExistsException"))
                .andExpect(jsonPath("$.details.email").value("woody@test.com"));
    }

    @Test
    @DisplayName("사용자 수정 성공: 200과 수정된 사용자를 반환한다")
    void update_success() throws Exception {
        // given
        UserUpdateRequest request = new UserUpdateRequest("buzz", null, null);
        given(userService.update(eq(userId), eq(request), any()))
                .willReturn(new UserDto(userId, "buzz", "woody@test.com", null, true));

        // when & then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
                        .file(jsonPart("userUpdateRequest", request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("buzz"));
    }

    @Test
    @DisplayName("사용자 수정 실패: 공백이나 잘못된 형식이면 400과 필드별 오류를 반환한다")
    void update_invalidRequest_fail() throws Exception {
        // given
        UserUpdateRequest request = new UserUpdateRequest(" ", "not-an-email", null);

        // when & then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
                        .file(jsonPart("userUpdateRequest", request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.details.newUsername").value("사용자 이름은 공백일 수 없습니다."))
                .andExpect(jsonPath("$.details.newEmail").value("이메일 형식이 올바르지 않습니다."));
        then(userService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("사용자 수정 실패: 존재하지 않는 사용자면 404를 반환한다")
    void update_notFound_fail() throws Exception {
        // given
        UserUpdateRequest request = new UserUpdateRequest("buzz", null, null);
        given(userService.update(eq(userId), any(), any()))
                .willThrow(UserNotFoundException.withId(userId));

        // when & then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
                        .file(jsonPart("userUpdateRequest", request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.details.userId").value(userId.toString()));
    }

    @Test
    @DisplayName("사용자 삭제 성공: 204를 반환한다")
    void delete_success() throws Exception {
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNoContent());
        then(userService).should().delete(userId);
    }

    @Test
    @DisplayName("사용자 삭제 실패: 존재하지 않는 사용자면 404를 반환한다")
    void delete_notFound_fail() throws Exception {
        // given
        willThrow(UserNotFoundException.withId(userId)).given(userService).delete(userId);

        // when & then
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("사용자 목록 조회 성공: 200과 목록을 반환한다")
    void findAll_success() throws Exception {
        // given
        given(userService.findAll())
                .willReturn(List.of(new UserDto(userId, "woody", "woody@test.com", null, true)));

        // when & then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("woody"));
    }

    @Test
    @DisplayName("사용자 상태 수정 성공: 200과 수정된 상태를 반환한다")
    void updateUserStatus_success() throws Exception {
        // given
        Instant now = Instant.parse("2025-01-01T00:00:00Z");
        UserStatusUpdateRequest request = new UserStatusUpdateRequest(now);
        given(userStatusService.updateByUserId(userId, request))
                .willReturn(new UserStatusDto(UUID.randomUUID(), userId, now));

        // when & then
        mockMvc.perform(patch("/api/users/{userId}/userStatus", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.lastActiveAt").value("2025-01-01T00:00:00Z"));
    }

    private MockMultipartFile jsonPart(String name, Object value) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(value));
    }
}