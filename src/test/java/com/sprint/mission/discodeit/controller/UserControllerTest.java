package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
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

import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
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

    @Test
    @DisplayName("사용자 생성 성공")
    void createUserSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        UserCreateRequest request = UserCreateRequest.builder()
                .username("user1234")
                .email("user1234@example.com")
                .password("1234")
                .build();

        UserDto userDto = UserDto.builder()
                .id(userId)
                .username(request.username())
                .email(request.email())
                .online(false)
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "userCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        when(userService.createUser(request, null))
                .thenReturn(userDto);

        // when & then
        mockMvc.perform(multipart("/api/users")
                        .file(requestPart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("user1234"))
                .andExpect(jsonPath("$.email").value("user1234@example.com"))
                .andExpect(jsonPath("$.online").value(false));

        verify(userService).createUser(request, null);
    }

    @Test
    @DisplayName("잘못된 이메일 형식으로 사용자 생성 실패")
    void createUserFail() throws Exception {
        // given
        UserCreateRequest request = UserCreateRequest.builder()
                .username("user1234")
                .email("invalid-email")
                .password("1234")
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "userCreateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        // when & then
        mockMvc.perform(multipart("/api/users")
                        .file(requestPart))
                .andExpect(status().isBadRequest());

        verify(userService, never()).createUser(any(), any());
    }

    @Test
    @DisplayName("사용자 목록 조회 성공")
    void findAllUsersSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        UserDto userDto = UserDto.builder()
                .id(userId)
                .username("user1234")
                .email("user1234@example.com")
                .online(false)
                .build();

        when(userService.findAllUsers())
                .thenReturn(List.of(userDto));

        // when & then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(userId.toString()))
                .andExpect(jsonPath("$[0].username").value("user1234"))
                .andExpect(jsonPath("$[0].email").value("user1234@example.com"));

        verify(userService).findAllUsers();
    }

    @Test
    @DisplayName("사용자가 없으면 빈 목록 반환")
    void findAllUsersEmpty() throws Exception {
        // given
        when(userService.findAllUsers())
                .thenReturn(List.of());

        // when & then
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(userService).findAllUsers();
    }

    @Test
    @DisplayName("사용자 수정 성공")
    void updateUserSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        UserUpdateRequest request = UserUpdateRequest.builder()
                .newUsername("newUser1234")
                .newEmail("newUser1234@example.com")
                .newPassword("5678")
                .build();

        UserDto userDto = UserDto.builder()
                .id(userId)
                .username(request.newUsername())
                .email(request.newEmail())
                .online(false)
                .build();

        MockMultipartFile requestPart = new MockMultipartFile(
                "userUpdateRequest",
                "",
                MediaType.APPLICATION_JSON_VALUE,
                objectMapper.writeValueAsBytes(request)
        );

        when(userService.updateUser(userId, request, null))
                .thenReturn(userDto);

        // when & then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
                        .file(requestPart))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.username").value("newUser1234"))
                .andExpect(jsonPath("$.email").value("newUser1234@example.com"));

        verify(userService).updateUser(userId, request, null);
    }

    @Test
    @DisplayName("잘못된 이메일 형식으로 사용자 수정 실패")
    void updateUserFail() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        UserUpdateRequest request = UserUpdateRequest.builder()
                .newEmail("invalid-email")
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
                .andExpect(status().isBadRequest());

        verify(userService, never()).updateUser(any(), any(), any());
    }

    @Test
    @DisplayName("사용자 삭제 성공")
    void deleteUserSuccess() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        // when & then
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNoContent());

        verify(userService).deleteUser(userId);
    }

    @Test
    @DisplayName("존재하지 않는 사용자 삭제 실패")
    void deleteUserFail() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        doThrow(new UserNotFoundException(userId))
                .when(userService).deleteUser(userId);

        // when & then
        mockMvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNotFound());

        verify(userService).deleteUser(userId);
    }
}
