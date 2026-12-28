package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.basic.BasicUserService;
import com.sprint.mission.discodeit.service.basic.BasicUserStatusService;
import com.sprint.mission.discodeit.validation.ContentValidator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
public class UserControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private BasicUserService userService;

    @MockitoBean
    private BasicUserStatusService userStatusService;

    @MockitoBean
    private ContentValidator validator;

    @Test
    @DisplayName("유저 조회 성공")
    void get_users_success_test() throws Exception {
        UserDto.Response user1 =
                new UserDto.Response(UUID.randomUUID(), "user1", "user1@example.com", null, true);
        UserDto.Response user2 =
                new UserDto.Response(UUID.randomUUID(), "user2", "user2@example.com", null, false);
        given(userService.findAll()).willReturn(List.of(user1, user2));

        mvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].username").value("user1"))
                .andExpect(jsonPath("$[1].username").value("user2"))
                .andExpect(jsonPath("$[0].email").value("user1@example.com"))
                .andExpect(jsonPath("$[1].email").value("user2@example.com"));
    }

    @Test
    @DisplayName("유저 생성 성공")
    void create_user_success_test() throws Exception {
        // given
        UserDto.CreateRequest request =
                new UserDto.CreateRequest("user1", "user1@example.com", "password1!");
        MockMultipartFile requestPart = new MockMultipartFile("userCreateRequest", null,
                MediaType.APPLICATION_JSON_VALUE, mapper.writeValueAsBytes(request));
        MockMultipartFile profilePart = new MockMultipartFile("profile", "photo.png",
                MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

        UUID profileId = UUID.randomUUID();
        BinaryContentDto.Request profileRequest = new BinaryContentDto.Request(
                "photo.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3}, 3L);
        UserDto.Response response = new UserDto.Response(UUID.randomUUID(), "user1", "user1@example.com",
                new BinaryContentDto.Response(profileId, "photo.png", 3L, MediaType.IMAGE_PNG_VALUE), true);
        given(validator.validate(profilePart)).willReturn(profileRequest);
        given(userService.create(any(UserDto.CreateRequest.class), same(profileRequest))).willReturn(response);

        // when, then
        mvc.perform(multipart("/api/users")
                        .file(requestPart)
                        .file(profilePart))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(response.getId().toString()))
                .andExpect(jsonPath("$.username").value("user1"))
                .andExpect(jsonPath("$.email").value("user1@example.com"))
                .andExpect(jsonPath("$.profile.id").value(profileId.toString()))
                .andExpect(jsonPath("$.online").value(true))
                .andExpect(jsonPath("$.password").doesNotExist());

        // 요청 JSON의 값이 서비스까지 그대로 전달됐는지 확인
        ArgumentCaptor<UserDto.CreateRequest> captor = ArgumentCaptor.forClass(UserDto.CreateRequest.class);
        verify(userService).create(captor.capture(), same(profileRequest));
        assertEquals("user1", captor.getValue().getUsername());
        assertEquals("user1@example.com", captor.getValue().getEmail());
        assertEquals("password1!", captor.getValue().getPassword());
    }

    @Test
    @DisplayName("username 또는 email이 이미 사용 중일 경우 유저 생성 실패")
    void create_user_duplicate_fail_test() throws Exception {
        // given
        UserDto.CreateRequest request =
                new UserDto.CreateRequest("user1", "user1@example.com", "password1!");
        MockMultipartFile requestPart = new MockMultipartFile("userCreateRequest", null,
                MediaType.APPLICATION_JSON_VALUE, mapper.writeValueAsBytes(request));
        given(userService.create(any(UserDto.CreateRequest.class), isNull()))
                .willThrow(new UserAlreadyExistsException(Map.of()));

        // when, then
        mvc.perform(multipart("/api/users").file(requestPart))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"));
    }

    @Test
    @DisplayName("email 형식이 올바르지 않을 경우 유저 생성 실패")
    void create_user_invalid_email_fail_test() throws Exception {
        // given
        UserDto.CreateRequest request =
                new UserDto.CreateRequest("user1", "not-an-email", "password1!");
        MockMultipartFile requestPart = new MockMultipartFile("userCreateRequest", null,
                MediaType.APPLICATION_JSON_VALUE, mapper.writeValueAsBytes(request));

        // when, then
        mvc.perform(multipart("/api/users").file(requestPart))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.email").exists());
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("유저 정보 없이 프로필만 보낼 경우 유저 생성 실패")
    void create_user_missing_request_part_fail_test() throws Exception {
        // given
        MockMultipartFile profilePart = new MockMultipartFile("profile", "photo.png",
                MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});

        // when, then
        mvc.perform(multipart("/api/users").file(profilePart))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        verifyNoInteractions(userService);
    }

    @Test
    @DisplayName("유저 삭제 성공")
    void delete_user_success_test() throws Exception {
        // given
        UUID userId = UUID.randomUUID();

        // when, then
        mvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(userService).delete(userId);
    }

    @Test
    @DisplayName("해당 id의 유저가 존재하지 않을 경우 유저 삭제 실패")
    void delete_user_not_found_fail_test() throws Exception {
        // given
        UUID userId = UUID.randomUUID();
        willThrow(new UserNotFoundException(Map.of("userId", userId))).given(userService).delete(userId);

        // when, then
        mvc.perform(delete("/api/users/{userId}", userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.details.userId").value(userId.toString()));
    }
}
