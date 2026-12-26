package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.controller.*;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.json.JsonMapper;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class RequestValidationTest {

    private final AuthService auth = mock(AuthService.class);
    private final UserService users = mock(UserService.class);
    private final UserStatusService userStatuses = mock(UserStatusService.class);
    private final ChannelService channels = mock(ChannelService.class);
    private final MessageService messages = mock(MessageService.class);
    private final ReadStatusService reads = mock(ReadStatusService.class);
    private final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    private final MockMvc mvc;

    RequestValidationTest() {
        validator.afterPropertiesSet();
        mvc = standaloneSetup(new AuthController(auth), new UserController(users, userStatuses),
                new ChannelController(channels), new MessageController(messages), new ReadStatusController(reads))
                .setMessageConverters(new MultipartJsonPartConverter(JsonMapper.builder().build()),
                        new JacksonJsonHttpMessageConverter())
                .setValidator(validator)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @AfterEach
    void closeValidator() {
        validator.close();
    }

    private MockPart messagePart(String body) {
        return new MockPart("messageCreateRequest", body.getBytes(StandardCharsets.UTF_8));
    }

    private MockPart registrationPart(String body) {
        return new MockPart("userCreateRequest", body.getBytes(StandardCharsets.UTF_8));
    }

    private MockPart updatePart(String body) {
        var part = new MockPart("userUpdateRequest", body.getBytes(StandardCharsets.UTF_8));
        part.getHeaders().setContentType(MediaType.TEXT_PLAIN);
        return part;
    }

    private void invalid(RequestBuilder request) throws Exception {
        mvc.perform(request)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void registrationRejectsBlankFieldsAndMalformedEmailWithoutEchoingPassword() throws Exception {
        invalid(multipart("/api/users").part(registrationPart(
                """
                {"username":"   ","email":"not-email","password":"secret-password"}
                """)));
        mvc.perform(multipart("/api/users").part(registrationPart(
                        """
                        {"username":"   ","email":"not-email","password":"secret-password"}
                        """)))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("secret-password"))));
        verifyNoInteractions(users);
    }

    @Test
    void registrationAcceptsPlainJsonPartWithOptionalProfile() throws Exception {
        UUID id = UUID.randomUUID();
        when(users.create(any())).thenReturn(new UserDto(id, "test", "test@example.com", null,
                true, Instant.now(), Instant.now()));
        MockPart user = registrationPart("""
                {"username":"test","email":"test@example.com","password":"valid-password"}
                """);
        user.getHeaders().setContentType(MediaType.TEXT_PLAIN);

        mvc.perform(multipart("/api/users").part(user)
                        .file(new MockMultipartFile("profile", "avatar.png", "image/png", new byte[]{1})))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()));
        ArgumentCaptor<UserCreateRequest> captor = ArgumentCaptor.forClass(UserCreateRequest.class);
        verify(users).create(captor.capture());
        assertEquals("test", captor.getValue().username());
        assertNotNull(captor.getValue().profileImage());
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

    @Test
    void registrationRejectsMalformedJsonBeforeCallingService() throws Exception {
        mvc.perform(multipart("/api/users").part(registrationPart("{invalid")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(users);
    }

    @Test
    void loginAndChannelCreationRejectMissingOrBlankValues() throws Exception {
        invalid(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"));
        invalid(post("/api/channels/public").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"  \"}"));
        invalid(post("/api/channels/private").contentType(MediaType.APPLICATION_JSON).content("{\"participantIds\":[]}"));
        invalid(post("/api/channels/private").contentType(MediaType.APPLICATION_JSON).content("{\"participantIds\":[null]}"));
        verifyNoInteractions(auth, channels);
    }

    @Test
    void messageCreationRequiresIdsButAllowsFileOnlyMessages() throws Exception {
        invalid(multipart("/api/messages").part(messagePart("{\"content\":\"hello\"}")));
        verifyNoInteractions(messages);

        UUID channelId = UUID.randomUUID();
        UUID authorId = UUID.randomUUID();
        when(messages.create(any())).thenReturn(new MessageDto(UUID.randomUUID(), Instant.now(), Instant.now(),
                "", channelId, new UserDto(authorId, "test", "test@example.com", null, true,
                        Instant.now(), Instant.now()), List.of()));
        mvc.perform(multipart("/api/messages")
                        .part(messagePart(
                                """
                                {"content":"","channelId":"%s","authorId":"%s"}
                                """.formatted(channelId, authorId)))
                        .file(new MockMultipartFile("attachments", "image.png", "image/png", new byte[]{1})))
                .andExpect(status().isCreated());
        ArgumentCaptor<MessageCreateRequest> captor = ArgumentCaptor.forClass(MessageCreateRequest.class);
        verify(messages).create(captor.capture());
        assertEquals(1, captor.getValue().attachments().size());
    }

    @Test
    void readAndActivityUpdatesRequireTimestamps() throws Exception {
        String id = UUID.randomUUID().toString();
        invalid(post("/api/readStatuses").contentType(MediaType.APPLICATION_JSON).content("{}"));
        invalid(patch("/api/readStatuses/" + id).contentType(MediaType.APPLICATION_JSON).content("{}"));
        invalid(patch("/api/users/" + id + "/userStatus").contentType(MediaType.APPLICATION_JSON).content("{}"));
        invalid(patch("/api/messages/" + id).contentType(MediaType.APPLICATION_JSON).content("{}"));
        verifyNoInteractions(reads, userStatuses, messages);
    }

    @Test
    void partialUpdatesRejectPresentBlankValuesAndBadEmail() throws Exception {
        String id = UUID.randomUUID().toString();
        invalid(multipart("/api/users/" + id).part(updatePart("{\"newUsername\":\"   \"}"))
                .with(request -> { request.setMethod("PATCH"); return request; }));
        invalid(multipart("/api/users/" + id).part(updatePart("{\"newEmail\":\"broken\"}"))
                .with(request -> { request.setMethod("PATCH"); return request; }));
        invalid(patch("/api/users/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"broken\"}"));
        invalid(patch("/api/channels/" + id).contentType(MediaType.APPLICATION_JSON).content("{\"newName\":\"\"}"));
        verifyNoInteractions(users, channels);
    }

    @Test
    void profileOnlyUpdateWithEmptyObjectRemainsValid() throws Exception {
        UUID id = UUID.randomUUID();
        when(users.update(any())).thenReturn(new UserDto(id, "test", "test@example.com",
                null, true, Instant.now(), Instant.now()));
        mvc.perform(multipart("/api/users/" + id)
                        .part(updatePart("{}"))
                        .file(new MockMultipartFile("profile", "profile.png", "image/png", new byte[]{1}))
                        .with(request -> { request.setMethod("PATCH"); return request; }))
                .andExpect(status().isOk());
        ArgumentCaptor<UserUpdateRequest> captor = ArgumentCaptor.forClass(UserUpdateRequest.class);
        verify(users).update(captor.capture());
        assertNull(captor.getValue().username());
        assertNull(captor.getValue().email());
        assertNotNull(captor.getValue().profileImage());
    }
}
