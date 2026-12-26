package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.StorageProcessingException;
import com.sprint.mission.discodeit.filter.TraceIdFilter;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RequestTraceErrorTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ErrorController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .addFilters(new TraceIdFilter())
            .build();

    @Test
    void errorResponseMatchesHeaderAndMdcDoesNotLeakBetweenRequests() throws Exception {
        MvcResult first = mvc.perform(get("/trace-test/bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("입력 오류"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andReturn();

        String firstId = first.getResponse().getHeader("X-Trace-Id");
        assertNotNull(firstId);
        assertDoesNotThrow(() -> UUID.fromString(firstId));
        assertEquals(firstId, ErrorController.observedId.get());
        mvc.perform(get("/trace-test/bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.traceId").value(ErrorController.observedId.get()));
        assertNotEquals(firstId, ErrorController.observedId.get());
        assertTrue(first.getResponse().getContentAsString().contains(firstId));
        assertNull(MDC.get("traceId"));
    }

    @Test
    void unexpectedErrorHidesInternalDetails() throws Exception {
        mvc.perform(get("/trace-test/failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.exceptionType").value("NullPointerException"))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.details").isMap())
                .andExpect(jsonPath("$.details").isEmpty())
                .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                .andExpect(jsonPath("$.message").value(
                        "서버 내부 오류가 발생했습니다. 잠시 후 다시 시도해주세요."))
                .andExpect(jsonPath("$.traceId").exists());
        assertNull(MDC.get("traceId"));
    }

    @Test
    void storageErrorKeepsPublicMessageAndHidesInternalDetails() throws Exception {
        MvcResult result = mvc.perform(get("/trace-test/storage-failure"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("STORAGE_PROCESSING_FAILED"))
                .andExpect(jsonPath("$.message").value("저장소에서 데이터를 처리하지 못했습니다."))
                .andExpect(jsonPath("$.exceptionType").value("StorageProcessingException"))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.details").isMap())
                .andExpect(jsonPath("$.details").isEmpty())
                .andReturn();

        var exception = assertInstanceOf(StorageProcessingException.class, result.getResolvedException());
        assertEquals("private-storage-cause", exception.getCause().getMessage());
        String response = result.getResponse().getContentAsString();
        assertFalse(response.contains("private-storage-message"));
        assertFalse(response.contains("private-storage-cause"));
        String traceId = result.getResponse().getHeader("X-Trace-Id");
        assertNotNull(traceId);
        assertTrue(response.contains(traceId));
    }

    @Test
    void frameworkErrorsPreserveStatusAndAllowHeader() throws Exception {
        mvc.perform(post("/trace-test/bad"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "GET"))
                .andExpect(jsonPath("$.exceptionType").value("HttpRequestMethodNotSupportedException"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.details").isMap())
                .andExpect(jsonPath("$.details").isEmpty())
                .andExpect(jsonPath("$.code").value("HTTP_405"));
        mvc.perform(post("/trace-test/json").contentType(MediaType.TEXT_PLAIN).content("text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.exceptionType").value("HttpMediaTypeNotSupportedException"))
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.details").isMap())
                .andExpect(jsonPath("$.details").isEmpty())
                .andExpect(jsonPath("$.code").value("HTTP_415"));
    }

    @Test
    void uploadLimitKeepsSizeMessageAndTraceId() throws Exception {
        mvc.perform(get("/trace-test/upload"))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.exceptionType").value("MaxUploadSizeExceededException"))
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.details").isMap())
                .andExpect(jsonPath("$.details").isEmpty())
                .andExpect(jsonPath("$.code").value("UPLOAD_SIZE_EXCEEDED"))
                .andExpect(jsonPath("$.message").value(
                        "첨부 파일 용량 제한을 초과했습니다. 파일 한 개는 최대 1MB, 전체 요청은 최대 10MB입니다."))
                .andExpect(jsonPath("$.traceId").exists());
    }

    @Test
    void filterRestoresExistingContextEvenWhenChainThrows() {
        String previous = MDC.get("traceId");
        MDC.put("traceId", "outer-context");
        MDC.put("otherKey", "preserve");
        try {
            assertThrows(IOException.class, () -> new TraceIdFilter().doFilter(
                    new MockHttpServletRequest(), new MockHttpServletResponse(),
                    (request, response) -> {
                        assertNotEquals("outer-context", MDC.get("traceId"));
                        throw new IOException("chain failed");
                    }));
            assertEquals("outer-context", MDC.get("traceId"));
            assertEquals("preserve", MDC.get("otherKey"));
        } finally {
            MDC.remove("otherKey");
            if (previous == null) {
                MDC.remove("traceId");
            } else {
                MDC.put("traceId", previous);
            }
        }
    }

    @RestController
    static class ErrorController {

        static final AtomicReference<String> observedId = new AtomicReference<>();

        @GetMapping("/trace-test/bad")
        public void badRequest() {
            observedId.set(MDC.get("traceId"));
            throw new IllegalArgumentException("입력 오류");
        }

        @GetMapping("/trace-test/failure")
        public void failure() {
            throw new NullPointerException("private-db-secret");
        }

        @GetMapping("/trace-test/storage-failure")
        public void storageFailure() {
            throw new StorageProcessingException("private-storage-message", new IOException("private-storage-cause"));
        }

        @GetMapping("/trace-test/upload")
        public void upload() {
            throw new MaxUploadSizeExceededException(1024 * 1024);
        }

        @PostMapping(value = "/trace-test/json", consumes = MediaType.APPLICATION_JSON_VALUE)
        public Map<String, String> json(@RequestBody Map<String, String> request) {
            return request;
        }
    }
}
