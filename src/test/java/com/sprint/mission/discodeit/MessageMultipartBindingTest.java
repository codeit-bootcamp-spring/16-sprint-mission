package com.sprint.mission.discodeit;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sprint.mission.discodeit.filter.TraceIdFilter;
import org.slf4j.LoggerFactory;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.controller.MessageController;
import com.sprint.mission.discodeit.controller.MultipartJsonPartConverter;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.MessageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class MessageMultipartBindingTest {

    private final MessageService service = mock(MessageService.class);
    private final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    private final MessageController controller = new MessageController(service);
    private final MockMvc mvc;
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();

    MessageMultipartBindingTest() {
        validator.afterPropertiesSet();
        mvc = standaloneSetup(controller)
                .setMessageConverters(new MultipartJsonPartConverter(JsonMapper.builder().build()),
                        new JacksonJsonHttpMessageConverter())
                .setValidator(validator)
                .setControllerAdvice(new GlobalExceptionHandler()).addFilters(new TraceIdFilter()).build();
    }

    @AfterEach
    void closeValidator() {
        validator.close();
    }

    private MockPart jsonPart(String content) {
        String json = """
                {"content":"%s","channelId":"%s","authorId":"%s"}
                """.formatted(content, channelId, authorId);
        return rawPart(json);
    }

    private MockPart rawPart(String json) {
        var part = new MockPart("messageCreateRequest", json.getBytes(StandardCharsets.UTF_8));
        part.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return part;
    }

    private void mockCreate() {
        var author = new UserDto(authorId, "test", "test@example.com", null, true, Instant.now(), Instant.now());
        when(service.create(any())).thenReturn(new MessageDto(messageId, Instant.now(), Instant.now(),
                "hello", channelId, author, List.of()));
    }

    @Test
    void responseContainsNestedDtosAndLegacyIdsWithoutFileBytes() throws Exception {
        var profile = new BinaryContentDto(UUID.randomUUID(), "avatar.png", 3L, "image/png");
        var author = new UserDto(authorId, "test", "test@example.com", profile, true, Instant.now(), Instant.now());
        var attachment = new BinaryContentDto(UUID.randomUUID(), "note.txt", 2L, "text/plain");
        when(service.create(any())).thenReturn(new MessageDto(messageId, Instant.now(), Instant.now(),
                "hello", channelId, author, List.of(attachment)));

        mvc.perform(multipart("/api/messages").part(jsonPart("hello")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.author.id").value(authorId.toString()))
                .andExpect(jsonPath("$.authorId").value(authorId.toString()))
                .andExpect(jsonPath("$.author.profileId").value(profile.id().toString()))
                .andExpect(jsonPath("$.author.profile.id").value(profile.id().toString()))
                .andExpect(jsonPath("$.author.profile.bytes").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.author.password").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.attachments[0].id").value(attachment.id().toString()))
                .andExpect(jsonPath("$.attachments[0].bytes").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.attachmentIds[0]").value(attachment.id().toString()));
    }

    @Test
    void bindsJsonPartWithoutAttachments() throws Exception {
        mockCreate();
        mvc.perform(multipart("/api/messages").part(jsonPart("hello")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/messages/" + messageId))
                .andExpect(jsonPath("$.id").value(messageId.toString()));
        ArgumentCaptor<MessageCreateRequest> captor = ArgumentCaptor.forClass(MessageCreateRequest.class);
        verify(service).create(captor.capture());
        assertEquals(channelId, captor.getValue().channelId());
        assertEquals(authorId, captor.getValue().authorId());
        assertEquals("hello", captor.getValue().content());
        assertTrue(captor.getValue().attachments().isEmpty());
    }

    @Test
    void keepsFileOnlyMessageAndMultipleAttachments() throws Exception {
        mockCreate();
        mvc.perform(multipart("/api/messages").part(jsonPart(""))
                        .file(new MockMultipartFile("attachments", "one.png", "image/png", new byte[]{1, 2}))
                        .file(new MockMultipartFile("attachments", "two.txt", "text/plain", new byte[]{3})))
                .andExpect(status().isCreated());
        ArgumentCaptor<MessageCreateRequest> captor = ArgumentCaptor.forClass(MessageCreateRequest.class);
        verify(service).create(captor.capture());
        var files = captor.getValue().attachments();
        assertEquals(2, files.size());
        assertEquals("one.png", files.get(0).fileName());
        assertArrayEquals(new byte[]{1, 2}, files.get(0).data());
        assertArrayEquals(new byte[]{3}, files.get(1).data());
    }

    @Test
    void enforcesOneMebibytePerAttachment() throws Exception {
        mockCreate();
        mvc.perform(multipart("/api/messages").part(jsonPart("hello"))
                        .file(new MockMultipartFile("attachments", "limit.bin", "application/octet-stream",
                                new byte[1024 * 1024])))
                .andExpect(status().isCreated());
        clearInvocations(service);

        mvc.perform(multipart("/api/messages").part(jsonPart("hello"))
                        .file(new MockMultipartFile("attachments", "oversized.bin", "application/octet-stream",
                                new byte[1024 * 1024 + 1])))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.code").value("UPLOAD_SIZE_EXCEEDED"));
        verifyNoInteractions(service);
    }

    @Test
    void reportsTheConfiguredMessageAttachmentLimit() throws Exception {
        ReflectionTestUtils.setField(controller, "maxAttachmentSize", DataSize.ofKilobytes(2));
        mockCreate();

        mvc.perform(multipart("/api/messages").part(jsonPart("hello"))
                        .file(new MockMultipartFile("attachments", "limit.bin", "application/octet-stream",
                                new byte[2048])))
                .andExpect(status().isCreated());
        clearInvocations(service);

        mvc.perform(multipart("/api/messages").part(jsonPart("hello"))
                        .file(new MockMultipartFile("attachments", "oversized.bin", "application/octet-stream",
                                new byte[2049])))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.code").value("UPLOAD_SIZE_EXCEEDED"))
                .andExpect(jsonPath("$.exceptionType").value("MessageAttachmentTooLargeException"))
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.details.maxBytes").value(2048))
                .andExpect(jsonPath("$.message").value("메시지 첨부 파일은 파일당 최대 2048바이트까지 가능합니다."));
        verifyNoInteractions(service);
    }

    @Test
    void invalidJsonReturns400BeforeServiceRuns() throws Exception {
        mvc.perform(multipart("/api/messages")
                        .part(rawPart("{broken")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_JSON"));
        verifyNoInteractions(service);
    }

    @Test
    void acceptsSwaggerJsonPartWithPlainTextContentType() throws Exception {
        mockCreate();
        var part = jsonPart("hello");
        part.getHeaders().setContentType(MediaType.TEXT_PLAIN);

        mvc.perform(multipart("/api/messages").part(part))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(messageId.toString()));
        verify(service).create(argThat(request -> request.content().equals("hello")
                && request.channelId().equals(channelId) && request.authorId().equals(authorId)));
    }

    @Test
    void nullJsonReturns400BeforeServiceRuns() throws Exception {
        mvc.perform(multipart("/api/messages")
                        .part(rawPart("null")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void attachmentReadFailureReturns500BeforeServiceRuns() throws Exception {
        var unreadable = new MockMultipartFile("attachments", "test.png", "image/png", new byte[]{1}) {
            @Override
            public byte[] getBytes() throws java.io.IOException {
                throw new java.io.IOException("private disk details");
            }
        };
        var logger = (Logger) LoggerFactory.getLogger(MessageController.class);
        var logs = new ListAppender<ILoggingEvent>();
        logs.start();
        logger.addAppender(logs);
        try {
            mvc.perform(multipart("/api/messages").part(jsonPart("hello")).file(unreadable))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.code").value("FILE_READ_FAILED"))
                    .andExpect(jsonPath("$.message").value("업로드된 파일을 읽지 못했습니다."));
            verifyNoInteractions(service);
            assertFalse(logs.list.stream().anyMatch(event -> event.getFormattedMessage().contains("메시지 생성 완료")));

            mockCreate();
            var response = mvc.perform(multipart("/api/messages").part(jsonPart("hello"))
                            .file(new MockMultipartFile("attachments", "test.png", "image/png", new byte[]{1})))
                    .andExpect(status().isCreated()).andReturn().getResponse();
            var success = logs.list.stream().filter(event -> event.getFormattedMessage()
                    .contains("method=POST path=/api/messages")).findFirst().orElseThrow();
            assertEquals(response.getHeader("X-Trace-Id"), success.getMDCPropertyMap().get("traceId"));
        } finally {
            logger.detachAppender(logs);
            logs.stop();
        }
    }

    @Test
    void emptyOrBlankContentWithoutAttachmentsReturns400() throws Exception {
        for (String content : List.of("", "   ")) {
            mvc.perform(multipart("/api/messages").part(jsonPart(content)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                    .andExpect(jsonPath("$.message").value("메시지 내용 또는 첨부 파일은 필수입니다."));
        }
        verifyNoInteractions(service);
    }

    @Test
    void omittedContentAndEmptyFilePlaceholderReturn400() throws Exception {
        String json = "{\"channelId\":\"%s\",\"authorId\":\"%s\"}".formatted(channelId, authorId);
        mvc.perform(multipart("/api/messages")
                        .part(rawPart(json))
                        .file(new MockMultipartFile("attachments", "", "application/octet-stream", new byte[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        verifyNoInteractions(service);
    }

    @Test
    void emptyPlaceholderDoesNotCreateAnAttachmentForTextMessage() throws Exception {
        mockCreate();
        mvc.perform(multipart("/api/messages").part(jsonPart("hello"))
                        .file(new MockMultipartFile("attachments", "", "application/octet-stream", new byte[0])))
                .andExpect(status().isCreated());
        ArgumentCaptor<MessageCreateRequest> captor = ArgumentCaptor.forClass(MessageCreateRequest.class);
        verify(service).create(captor.capture());
        assertTrue(captor.getValue().attachments().isEmpty());
    }

    @Test
    void omittedContentWithRealAttachmentIsAccepted() throws Exception {
        mockCreate();
        String json = "{\"channelId\":\"%s\",\"authorId\":\"%s\"}".formatted(channelId, authorId);
        mvc.perform(multipart("/api/messages")
                        .part(rawPart(json))
                        .file(new MockMultipartFile("attachments", "test.png", "image/png", new byte[]{1})))
                .andExpect(status().isCreated());
        ArgumentCaptor<MessageCreateRequest> captor = ArgumentCaptor.forClass(MessageCreateRequest.class);
        verify(service).create(captor.capture());
        assertNull(captor.getValue().content());
        assertEquals(1, captor.getValue().attachments().size());
    }

    @Test
    void serviceRequestAlsoRejectsEmptyMessages() {
        assertThrows(InvalidInputException.class,
                () -> new MessageCreateRequest(null, channelId, authorId, null));
        assertThrows(InvalidInputException.class,
                () -> new MessageCreateRequest("  ", channelId, authorId, List.of()));
    }
}
