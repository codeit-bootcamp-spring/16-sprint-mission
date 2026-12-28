package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.user.InvalidPasswordException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.AuthService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@ActiveProfiles("test")
public class AuthControllerTest {

    @MockitoBean
    private AuthService authService;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    @DisplayName("로그인 성공")
    void login_success() throws Exception {
        // given
        UserDto.LoginRequest request = new UserDto.LoginRequest("user1", "password1!");
        UserDto.Response response =
                new UserDto.Response(UUID.randomUUID(), "user1", "user1@example.com", null, true);
        given(authService.login(any(UserDto.LoginRequest.class))).willReturn(response);

        // when, then
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(response.getId().toString()))
                .andExpect(jsonPath("$.username").value("user1"))
                .andExpect(jsonPath("$.email").value("user1@example.com"))
                .andExpect(jsonPath("$.online").value(true))
                .andExpect(jsonPath("$.password").doesNotExist());

        // 요청 JSON의 값이 서비스까지 그대로 전달됐는지 확인
        ArgumentCaptor<UserDto.LoginRequest> captor = ArgumentCaptor.forClass(UserDto.LoginRequest.class);
        verify(authService).login(captor.capture());
        assertEquals("user1", captor.getValue().getUsername());
        assertEquals("password1!", captor.getValue().getPassword());
    }

    @Test
    @DisplayName("해당 유저가 존재하지 않을 경우 로그인 실패")
    void login_user_not_found_fail() throws Exception {
        // given
        UserDto.LoginRequest request = new UserDto.LoginRequest("none", "password1!");
        given(authService.login(any(UserDto.LoginRequest.class)))
                .willThrow(new UserNotFoundException(Map.of()));

        // when, then
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("비밀번호가 일치하지 않을 경우 로그인 실패")
    void login_invalid_password_fail() throws Exception {
        // given
        UserDto.LoginRequest request = new UserDto.LoginRequest("user1", "wrongPassword1!");
        given(authService.login(any(UserDto.LoginRequest.class)))
                .willThrow(new InvalidPasswordException(Map.of()));

        // when, then
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PASSWORD"));
    }

    @Test
    @DisplayName("username이 없을 경우 로그인 실패")
    void login_username_missing_fail() throws Exception {
        // given
        UserDto.LoginRequest request = new UserDto.LoginRequest(null, "password1!");

        // when, then
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.username").exists());
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("password에 공백이 있을 경우 로그인 실패")
    void login_password_with_space_fail() throws Exception {
        // given
        UserDto.LoginRequest request = new UserDto.LoginRequest("user1", "secret 1");

        // when, then
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.password").exists())
                // 거절된 비밀번호가 응답에 노출되지 않는지 확인
                .andExpect(content().string(not(containsString("secret 1"))));

        verifyNoInteractions(authService);
    }
}
