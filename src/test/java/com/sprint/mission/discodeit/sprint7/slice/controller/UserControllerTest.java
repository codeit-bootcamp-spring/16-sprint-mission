package com.sprint.mission.discodeit.sprint7.slice.controller;

import com.sprint.mission.discodeit.controller.UserController;
import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.user.UserAlreadyExistsException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@ActiveProfiles("test")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserStatusService userStatusService;

    private final UserCreateRequest registration =
            new UserCreateRequest("alice", "alice@example.com", "password123", null);

    private MockMultipartFile registrationPart() {
        return new MockMultipartFile("userCreateRequest", "", MediaType.APPLICATION_JSON_VALUE, """
                {"username":"alice","email":"alice@example.com","password":"password123"}
                """.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void createUserReturnsCreatedWithLocationAndNoPassword() throws Exception {
        var id = UUID.randomUUID();
        var user = new UserDto(id, registration.username(), registration.email(), null,
                true, Instant.now(), Instant.now());
        given(userService.create(registration)).willReturn(user);

        mockMvc.perform(multipart("/api/users").file(registrationPart()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/users/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.password").doesNotHaveJsonPath());

        then(userService).should().create(registration);
    }

    @Test
    void duplicateUsernameReturnsConflictWithFieldAndTraceId() throws Exception {
        given(userService.create(registration)).willThrow(UserAlreadyExistsException.forUsername());

        mockMvc.perform(multipart("/api/users").file(registrationPart()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER"))
                .andExpect(jsonPath("$.message").value("이미 사용 중인 사용자 이름입니다."))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.details.field").value("username"))
                .andExpect(jsonPath("$.exceptionType").value("UserAlreadyExistsException"))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(result -> jsonPath("$.traceId")
                        .value(result.getResponse().getHeader("X-Trace-Id")).match(result));

        then(userService).should().create(registration);
    }
}
