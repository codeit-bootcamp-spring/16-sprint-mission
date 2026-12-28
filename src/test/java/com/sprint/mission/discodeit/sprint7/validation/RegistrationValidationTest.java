package com.sprint.mission.discodeit.sprint7.validation;

import com.sprint.mission.discodeit.controller.*;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockPart;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class RegistrationValidationTest {

    private final UserService users = mock(UserService.class);
    private final MockMvc mvc = standaloneSetup(new UserController(users, mock(UserStatusService.class)))
            .setMessageConverters(new MultipartJsonPartConverter(JsonMapper.builder().build()),
                    new JacksonJsonHttpMessageConverter())
            .setControllerAdvice(new GlobalExceptionHandler()).build();

    private MockPart registrationPart(String body) {
        return new MockPart("userCreateRequest", body.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void registrationAcceptsFiftyCharacterUsernameAndRejectsFiftyOne() throws Exception {
        String username = "a".repeat(50);
        String body = """
                {"username":"%s","email":"test@example.com","password":"valid-password"}
                """;
        when(users.create(any())).thenReturn(new UserDto(UUID.randomUUID(), username, "test@example.com",
                null, true, Instant.now(), Instant.now()));

        mvc.perform(multipart("/api/users").part(registrationPart(body.formatted(username))))
                .andExpect(status().isCreated());
        ArgumentCaptor<UserCreateRequest> captor = ArgumentCaptor.forClass(UserCreateRequest.class);
        verify(users).create(captor.capture());
        assertEquals(username, captor.getValue().username());

        mvc.perform(multipart("/api/users").part(registrationPart(body.formatted(username + "a"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.exceptionType").value("MethodArgumentNotValidException"))
                .andExpect(jsonPath("$.message").value("username: 사용자 이름은 50자 이하여야 합니다."))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(result -> jsonPath("$.traceId")
                        .value(result.getResponse().getHeader("X-Trace-Id")).match(result));
        verifyNoMoreInteractions(users);
    }
}
