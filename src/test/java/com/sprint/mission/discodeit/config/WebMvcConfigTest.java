package com.sprint.mission.discodeit.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.OutputStreamAppender;
import ch.qos.logback.core.read.ListAppender;
import com.sprint.mission.discodeit.controller.UserController;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(UserController.class)
@Import({WebMvcConfig.class, MDCLoggingInterceptor.class})
@ActiveProfiles("test")
class WebMvcConfigTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private UserStatusService userStatusService;

    @BeforeEach
    void setUp() {
        MDC.clear();
    }

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    private void assertRequestMdcCleared() {
        assertThat(MDC.get("requestId")).isNull();
        assertThat(MDC.get("requestMethod")).isNull();
        assertThat(MDC.get("requestUrl")).isNull();
    }

    @Test
    @DisplayName("MVC 요청 처리 중 MDC가 설정되고 응답 헤더와 같은 ID를 사용한다")
    void registeredInterceptorSetsContextDuringRequestAndClearsAfterCompletion() throws Exception {
        AtomicReference<Map<String, String>> captured = new AtomicReference<>();
        when(userService.findAll()).thenAnswer(invocation -> {
            captured.set(MDC.getCopyOfContextMap());
            return List.of();
        });

        MvcResult result = mvc.perform(get("/api/users").queryParam("page", "2"))
                .andExpect(status().isOk()).andReturn();

        String requestId = result.getResponse().getHeader("Discodeit-Request-ID");
        assertThat(requestId).isNotBlank();
        assertThat(UUID.fromString(requestId).toString()).isEqualTo(requestId);
        assertThat(captured.get()).containsEntry("requestId", requestId)
                .containsEntry("requestMethod", "GET").containsEntry("requestUrl", "/api/users");
        verify(userService).findAll();
        assertRequestMdcCleared();
    }

    @Test
    @DisplayName("동일 스레드에서 연속 처리해도 요청마다 다른 ID를 응답한다")
    void consecutiveRequestsHaveDifferentIds() throws Exception {
        when(userService.findAll()).thenReturn(List.of());

        MvcResult first = mvc.perform(get("/api/users")).andExpect(status().isOk()).andReturn();
        assertRequestMdcCleared();
        MvcResult second = mvc.perform(get("/api/users")).andExpect(status().isOk()).andReturn();

        assertThat(second.getResponse().getHeader("Discodeit-Request-ID")).isNotBlank()
                .isNotEqualTo(first.getResponse().getHeader("Discodeit-Request-ID"));
        assertRequestMdcCleared();
    }

    @Test
    @DisplayName("예외 응답에도 요청 ID 헤더가 있고 요청 종료 후 MDC가 정리된다")
    void exceptionResponseKeepsRequestIdAndClearsContext() throws Exception {
        UUID id = UUID.randomUUID();
        AtomicReference<String> capturedId = new AtomicReference<>();
        doAnswer(invocation -> {
            capturedId.set(MDC.get("requestId"));
            throw new UserNotFoundException(id);
        }).when(userService).delete(id);

        MvcResult result = mvc.perform(delete("/api/users/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND")).andReturn();

        assertThat(capturedId.get()).isNotBlank();
        assertThat(result.getResponse().getHeader("Discodeit-Request-ID")).isEqualTo(capturedId.get());
        verify(userService).delete(id);
        assertRequestMdcCleared();
    }

    @Test
    @DisplayName("요청 중 로그에 MDC가 담기고 콘솔·파일 패턴에 지정한 형식으로 출력된다")
    void consoleAndFilePatternsIncludeRequestContext() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(WebMvcConfigTest.class);
        ListAppender<ILoggingEvent> events = new ListAppender<>() {
            @Override
            protected void append(ILoggingEvent event) {
                // 요청 종료 후에도 로그 발생 시점의 MDC 값을 검사할 수 있도록 보관한다.
                event.prepareForDeferredProcessing();
                super.append(event);
            }
        };
        events.start();
        logger.addAppender(events);
        try {
            when(userService.findAll()).thenAnswer(invocation -> {
                logger.info("request logging probe");
                return List.of();
            });

            MvcResult result = mvc.perform(get("/api/users")).andExpect(status().isOk()).andReturn();

            String requestId = result.getResponse().getHeader("Discodeit-Request-ID");
            assertThat(events.list).hasSize(1);
            ILoggingEvent event = events.list.get(0);
            assertThat(event.getMDCPropertyMap()).containsEntry("requestId", requestId)
                    .containsEntry("requestMethod", "GET").containsEntry("requestUrl", "/api/users");
            Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
            for (String appenderName : List.of("CONSOLE", "FILE")) {
                assertThat(root.getAppender(appenderName)).isInstanceOf(OutputStreamAppender.class);
                OutputStreamAppender<?> appender = (OutputStreamAppender<?>) root.getAppender(appenderName);
                assertThat(appender.getEncoder()).isInstanceOf(PatternLayoutEncoder.class);
                PatternLayoutEncoder encoder = (PatternLayoutEncoder) appender.getEncoder();
                String rendered = encoder.getLayout().doLayout(event);
                assertThat(rendered).matches("\\d{2}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} "
                        + "\\[[^\\r\\n]+\\] INFO  \\S{1,36} \\[" + requestId
                        + " \\| GET \\| /api/users\\] - request logging probe\\R");
            }
            assertRequestMdcCleared();
        } finally {
            logger.detachAppender(events);
            events.stop();
        }
    }
}
