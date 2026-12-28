package com.sprint.mission.discodeit.sprint7.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sprint.mission.discodeit.config.MDCLoggingInterceptor;
import com.sprint.mission.discodeit.filter.TraceIdFilter;
import org.slf4j.LoggerFactory;

import com.sprint.mission.discodeit.controller.MessageController;
import com.sprint.mission.discodeit.controller.MultipartJsonPartConverter;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.service.MessageService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.test.web.servlet.MockMvc;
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

class FileUploadLoggingTest {

    private final MessageService service = mock(MessageService.class);
    private final LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    private final MessageController controller = new MessageController(service);
    private final MockMvc mvc;
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();

    FileUploadLoggingTest() {
        validator.afterPropertiesSet();
        mvc = standaloneSetup(controller)
                .setMessageConverters(new MultipartJsonPartConverter(JsonMapper.builder().build()),
                        new JacksonJsonHttpMessageConverter())
                .setValidator(validator)
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new TraceIdFilter())
                .addInterceptors(new MDCLoggingInterceptor()).build();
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
    void logsUploadPathAndTraceIdOnlyAfterSuccessfulCreation() throws Exception {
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
                    .contains("메시지 생성 완료")).findFirst().orElseThrow();
            assertEquals(response.getHeader("X-Trace-Id"), success.getMDCPropertyMap().get("traceId"));
            assertEquals("POST", success.getMDCPropertyMap().get("requestMethod"));
            assertEquals("/api/messages", success.getMDCPropertyMap().get("requestUrl"));
            assertFalse(success.getFormattedMessage().contains("method="));
            assertFalse(success.getFormattedMessage().contains("path="));
        } finally {
            logger.detachAppender(logs);
            logs.stop();
        }
    }
}
