package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.controller.MessageController;
import com.sprint.mission.discodeit.controller.MultipartJsonPartConverter;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.MessageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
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

class MessageErrorResponseTest {

    private final MessageService service = mock(MessageService.class);
    private final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    private final MessageController controller = new MessageController(service);
    private final MockMvc mvc;
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();

    MessageErrorResponseTest() {
        validator.afterPropertiesSet();
        mvc = standaloneSetup(controller)
                .setMessageConverters(new MultipartJsonPartConverter(JsonMapper.builder().build()),
                        new JacksonJsonHttpMessageConverter())
                .setValidator(validator)
                .setControllerAdvice(new GlobalExceptionHandler()).build();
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
    void serviceRequestAlsoRejectsEmptyMessages() {
        assertThrows(InvalidInputException.class,
                () -> new MessageCreateRequest(null, channelId, authorId, null));
        assertThrows(InvalidInputException.class,
                () -> new MessageCreateRequest("  ", channelId, authorId, List.of()));
    }
}
