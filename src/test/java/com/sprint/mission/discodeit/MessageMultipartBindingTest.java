package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.controller.MessageController;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.MessageService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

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
    private final MockMvc mvc = standaloneSetup(new MessageController(service))
            .setControllerAdvice(new GlobalExceptionHandler()).build();
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();

    private MockMultipartFile jsonPart(String content) {
        String json = """
                {"content":"%s","channelId":"%s","authorId":"%s"}
                """.formatted(content, channelId, authorId);
        return new MockMultipartFile("messageCreateRequest", "", "application/json",
                json.getBytes(StandardCharsets.UTF_8));
    }

    private void mockCreate() {
        var author = new UserDto(authorId, "test", "test@example.com", null, true, Instant.now(), Instant.now());
        when(service.create(any())).thenReturn(new MessageDto(messageId, Instant.now(), Instant.now(),
                "hello", channelId, author, List.of()));
    }

    @Test
    void responseContainsNestedDtosAndLegacyIdsWithoutFileBytes() throws Exception {
        var profile = new BinaryContentDto(UUID.randomUUID(), "avatar.png", 3L, "image/png", null);
        var author = new UserDto(authorId, "test", "test@example.com", profile, true, Instant.now(), Instant.now());
        var attachment = new BinaryContentDto(UUID.randomUUID(), "note.txt", 2L, "text/plain", null);
        when(service.create(any())).thenReturn(new MessageDto(messageId, Instant.now(), Instant.now(),
                "hello", channelId, author, List.of(attachment)));

        mvc.perform(multipart("/api/messages").file(jsonPart("hello")))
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
        mvc.perform(multipart("/api/messages").file(jsonPart("hello")))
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
        mvc.perform(multipart("/api/messages").file(jsonPart(""))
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
    void invalidJsonReturns400BeforeServiceRuns() throws Exception {
        mvc.perform(multipart("/api/messages")
                        .file(new MockMultipartFile("messageCreateRequest", "", "application/json",
                                "{broken".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_JSON"));
        verifyNoInteractions(service);
    }

    @Test
    void wrongPartTypeReturns415BeforeServiceRuns() throws Exception {
        mvc.perform(multipart("/api/messages")
                        .file(new MockMultipartFile("messageCreateRequest", "", MediaType.TEXT_PLAIN_VALUE,
                                "{}".getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isUnsupportedMediaType());
        verifyNoInteractions(service);
    }

    @Test
    void nullJsonReturns400BeforeServiceRuns() throws Exception {
        mvc.perform(multipart("/api/messages")
                        .file(new MockMultipartFile("messageCreateRequest", "", "application/json",
                                "null".getBytes(StandardCharsets.UTF_8))))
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
        mvc.perform(multipart("/api/messages").file(jsonPart("hello")).file(unreadable))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("FILE_READ_FAILED"))
                .andExpect(jsonPath("$.message").value("업로드된 파일을 읽지 못했습니다."));
        verifyNoInteractions(service);
    }

    @Test
    void emptyOrBlankContentWithoutAttachmentsReturns400() throws Exception {
        for (String content : List.of("", "   ")) {
            mvc.perform(multipart("/api/messages").file(jsonPart(content)))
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
                        .file(new MockMultipartFile("messageCreateRequest", "", "application/json",
                                json.getBytes(StandardCharsets.UTF_8)))
                        .file(new MockMultipartFile("attachments", "", "application/octet-stream", new byte[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
        verifyNoInteractions(service);
    }

    @Test
    void emptyPlaceholderDoesNotCreateAnAttachmentForTextMessage() throws Exception {
        mockCreate();
        mvc.perform(multipart("/api/messages").file(jsonPart("hello"))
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
                        .file(new MockMultipartFile("messageCreateRequest", "", "application/json",
                                json.getBytes(StandardCharsets.UTF_8)))
                        .file(new MockMultipartFile("attachments", "test.png", "image/png", new byte[]{1})))
                .andExpect(status().isCreated());
        ArgumentCaptor<MessageCreateRequest> captor = ArgumentCaptor.forClass(MessageCreateRequest.class);
        verify(service).create(captor.capture());
        assertNull(captor.getValue().content());
        assertEquals(1, captor.getValue().attachments().size());
    }

    @Test
    void serviceRequestAlsoRejectsEmptyMessages() {
        assertThrows(IllegalArgumentException.class,
                () -> new MessageCreateRequest(null, channelId, authorId, null));
        assertThrows(IllegalArgumentException.class,
                () -> new MessageCreateRequest("  ", channelId, authorId, List.of()));
    }
}
