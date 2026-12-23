package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.request.users.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.users.UserUpdateRequest;
import com.sprint.mission.discodeit.exception.user.DuplicateEmailException;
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
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * UserService를 모의하여 요청 바인딩, 검증, 상태 코드, JSON 응답을 검증합니다.
 */
@WebMvcTest(UserController.class)
@ActiveProfiles("test")
@DisplayName("사용자 컨트롤러 슬라이스 테스트")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserStatusService userStatusService;

    private final UUID id = UUID.randomUUID();

    /** 같은 입력이 가입과 부분 수정에서 동일하게 거절되는지 확인합니다. */
    @Test
    @DisplayName("가입과 수정 모두 이름, 이메일, 비밀번호에 공백을 허용하지 않는다")
    void createAndUpdate_rejectWhitespace() throws Exception {
        // Given - 세 항목 모두 중간에 공백이 있는 요청을 준비한다.
        String create = """
                {"username":"mi na","email":"mi na@example.org","password":"sec ret"}
                """;
        String update = """
                {"newUsername":"mi na","newEmail":"mi na@example.org","newPassword":"sec ret"}
                """;

        // When & Then - 이메일은 형식 오류도 발생할 수 있어 공백 오류의 포함 여부를 확인한다.
        mockMvc.perform(multipart("/api/users").file(jsonPart("userCreateRequest", create)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.username").value("사용자 이름에는 공백을 포함할 수 없습니다."))
                .andExpect(jsonPath("$.details.email").value(org.hamcrest.Matchers.containsString("이메일에는 공백을 포함할 수 없습니다.")))
                .andExpect(jsonPath("$.details.password").value("비밀번호는 공백을 포함할 수 없습니다."));

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", id)
                        .file(jsonPart("userUpdateRequest", update)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.newUsername").value("사용자 이름에는 공백을 포함할 수 없습니다."))
                .andExpect(jsonPath("$.details.newEmail").value(org.hamcrest.Matchers.containsString("이메일에는 공백을 포함할 수 없습니다.")))
                .andExpect(jsonPath("$.details.newPassword").value("비밀번호는 공백을 포함할 수 없습니다."));

        then(userService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("가입 시 이름, 이메일, 비밀번호를 생략하면 필수 오류를 반환한다")
    void createUser_requiresAllFields() throws Exception {
        mockMvc.perform(multipart("/api/users").file(jsonPart("userCreateRequest", "{}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.username").value("사용자 이름은 필수입니다."))
                .andExpect(jsonPath("$.details.email").value("이메일은 필수입니다."))
                .andExpect(jsonPath("$.details.password").value("비밀번호는 필수입니다."));

        then(userService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("사용자를 생성하면 201과 사용자 JSON을 반환한다")
    void createUser_returnsCreatedUser() throws Exception {
        // Given
        UserCreateRequest request =
                new UserCreateRequest("mina", "mina@example.org", "secret");
        MockMultipartFile profile = new MockMultipartFile(
                "profile", "a.png", MediaType.IMAGE_PNG_VALUE, new byte[]{1, 2, 3});
        given(userService.createUser(eq(request), any(MultipartFile.class)))
                .willReturn(new UserDto(id, "mina", "mina@example.org", null, true));

        // When & Then
        mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", """
                                {"username":"mina","email":"mina@example.org","password":"secret"}
                                """))
                        .file(profile))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.username").value("mina"))
                .andExpect(jsonPath("$.online").value(true));
    }

    @Test
    @DisplayName("이메일 형식이 잘못되면 400을 반환하고 서비스를 호출하지 않는다")
    void createUser_rejectsInvalidEmail() throws Exception {
        mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", """
                                {"username":"mina","email":"wrong","password":"secret"}
                                """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.details.email").value("올바른 이메일 형식이 아닙니다."));

        then(userService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("사용자를 수정하면 200과 수정된 JSON을 반환한다")
    void updateUser_returnsUpdatedUser() throws Exception {
        // Given
        UserUpdateRequest request = new UserUpdateRequest("june", null, null);
        given(userService.updateUser(eq(id), eq(request), isNull()))
                .willReturn(new UserDto(id, "june", "mina@example.org", null, true));

        // When & Then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", id)
                        .file(jsonPart("userUpdateRequest", """
                                {"newUsername":"june"}
                                """)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("june"));
    }

    @Test
    @DisplayName("없는 사용자를 수정하면 404와 오류 JSON을 반환한다")
    void updateUser_returnsNotFound() throws Exception {
        // Given
        given(userService.updateUser(eq(id), any(UserUpdateRequest.class), isNull()))
                .willThrow(new UserNotFoundException(id));

        // When & Then
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", id)
                        .file(jsonPart("userUpdateRequest", """
                                {"newUsername":"june"}
                                """)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"))
                .andExpect(jsonPath("$.details.userId").value(id.toString()));
    }

    @Test
    @DisplayName("이미 사용 중인 이메일로 생성하면 409를 반환한다")
    void createUser_returnsConflict() throws Exception {
        // Given
        given(userService.createUser(any(UserCreateRequest.class), isNull()))
                .willThrow(new DuplicateEmailException());

        // When & Then
        mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", """
                                {"username":"mina","email":"mina@example.org","password":"secret"}
                                """)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_EMAIL"))
                .andExpect(jsonPath("$.exceptionType").value("DuplicateEmailException"));
    }

    @Test
    @DisplayName("사용자를 삭제하면 204를 반환한다")
    void deleteUser_returnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/users/{userId}", id))
                .andExpect(status().isNoContent());

        then(userService).should().deleteUser(id);
    }

    @Test
    @DisplayName("없는 사용자를 삭제하면 404를 반환한다")
    void deleteUser_returnsNotFound() throws Exception {
        // Given
        willThrow(new UserNotFoundException(id)).given(userService).deleteUser(id);

        // When & Then
        mockMvc.perform(delete("/api/users/{userId}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    @Test
    @DisplayName("전체 사용자 목록을 JSON 배열로 반환한다")
    void findAllUser_returnsUsers() throws Exception {
        given(userService.readAllUser()).willReturn(
                List.of(new UserDto(id, "mina", "mina@example.org", null, true)));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("mina"));
    }

    @Test
    @DisplayName("수정할 이름에 공백이 있으면 400을 반환한다")
    void updateUser_rejectsUsernameWithSpace() throws Exception {
        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/users/{userId}", id)
                        .file(jsonPart("userUpdateRequest", """
                                {"newUsername":"mi na"}
                                """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.newUsername")
                        .value("사용자 이름에는 공백을 포함할 수 없습니다."));

        then(userService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("사용자 ID가 UUID 형식이 아니면 400을 반환한다")
    void deleteUser_rejectsInvalidId() throws Exception {
        mockMvc.perform(delete("/api/users/{userId}", "wrong-id"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        then(userService).shouldHaveNoInteractions();
    }

    private MockMultipartFile jsonPart(String name, String json) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE,
                json.getBytes(StandardCharsets.UTF_8));
    }
}