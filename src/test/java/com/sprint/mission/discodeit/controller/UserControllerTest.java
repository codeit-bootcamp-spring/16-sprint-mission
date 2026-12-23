package com.sprint.mission.discodeit.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.exception.ErrorCodeStatusMapper;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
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

  @Test
  @DisplayName("사용자 생성 성공 - 201")
  void create_success() throws Exception {
    // given
    UUID userId = UUID.randomUUID();
    UserCreateRequest request = new UserCreateRequest("jiseop", "jiseop@test.com", "password");
    given(userService.create(any(UserCreateRequest.class), any()))
        .willReturn(new UserDto(userId, "jiseop", "jiseop@test.com", null, true));

    // when & then
    mockMvc.perform(multipart("/api/users")
            .file(jsonPart("userCreateRequest", request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(userId.toString()))
        .andExpect(jsonPath("$.username").value("jiseop"))
        .andExpect(jsonPath("$.email").value("jiseop@test.com"))
        .andExpect(jsonPath("$.online").value(true));
  }

  @Test
  @DisplayName("사용자 생성 실패 - 유효성 검증에 실패하면 400과 필드별 메시지를 반환한다")
  void create_fail_validation() throws Exception {
    // given
    UserCreateRequest request = new UserCreateRequest("", "email-형식-아님", "password");

    // when & then
    mockMvc.perform(multipart("/api/users")
            .file(jsonPart("userCreateRequest", request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
        .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.details.username").value("사용자 이름은 필수입니다."))
        .andExpect(jsonPath("$.details.email").value("이메일 형식이 올바르지 않습니다."));
    then(userService).should(never()).create(any(), any());
  }

  @Test
  @DisplayName("사용자 수정 성공 - 200")
  void update_success() throws Exception {
    // given
    UUID userId = UUID.randomUUID();
    UserUpdateRequest request = new UserUpdateRequest("new", null, null);
    given(userService.update(eq(userId), any(UserUpdateRequest.class), any()))
        .willReturn(new UserDto(userId, "new", "jiseop@test.com", null, true));

    // when & then
    mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
            .file(jsonPart("userUpdateRequest", request)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.username").value("new"));
  }

  @Test
  @DisplayName("사용자 수정 실패 - 존재하지 않는 사용자면 404")
  void update_fail_userNotFound() throws Exception {
    // given
    UUID userId = UUID.randomUUID();
    UserUpdateRequest request = new UserUpdateRequest("new", null, null);
    given(userService.update(eq(userId), any(UserUpdateRequest.class), any()))
        .willThrow(new UserNotFoundException(userId));

    // when & then
    mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", userId)
            .file(jsonPart("userUpdateRequest", request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
  }

  @Test
  @DisplayName("사용자 삭제 성공 - 204")
  void delete_success() throws Exception {
    // given
    UUID userId = UUID.randomUUID();

    // when & then
    mockMvc.perform(delete("/api/users/{userId}", userId))
        .andExpect(status().isNoContent());
    then(userService).should().delete(userId);
  }

  @Test
  @DisplayName("사용자 삭제 실패 - 존재하지 않는 사용자면 404와 ErrorResponse를 반환한다")
  void delete_fail_userNotFound() throws Exception {
    // given
    UUID userId = UUID.randomUUID();
    willThrow(new UserNotFoundException(userId)).given(userService).delete(userId);

    // when & then
    mockMvc.perform(delete("/api/users/{userId}", userId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
        .andExpect(jsonPath("$.message").value("사용자를 찾을 수 없습니다."))
        .andExpect(jsonPath("$.details.userId").value(userId.toString()))
        .andExpect(jsonPath("$.exceptionType").value("UserNotFoundException"))
        .andExpect(jsonPath("$.status").value(404));
  }

  @Test
  @DisplayName("사용자 목록 조회 성공 - 200")
  void findAll_success() throws Exception {
    // given
    given(userService.findAll()).willReturn(List.of(
        new UserDto(UUID.randomUUID(), "user1", "user1@test.com", null, true),
        new UserDto(UUID.randomUUID(), "user2", "user2@test.com", null, false)
    ));

    // when & then
    mockMvc.perform(get("/api/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].username").value("user1"))
        .andExpect(jsonPath("$[1].username").value("user2"));
  }

  // multipart 요청 안에 JSON을 넣을 때 사용
  private MockMultipartFile jsonPart(String name, Object value) {
    return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
        objectMapper.writeValueAsBytes(value));
  }
}
