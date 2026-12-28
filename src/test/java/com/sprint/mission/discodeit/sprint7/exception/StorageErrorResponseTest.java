package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.StorageProcessingException;
import com.sprint.mission.discodeit.filter.TraceIdFilter;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StorageErrorResponseTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new StorageFailureController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .addFilters(new TraceIdFilter())
            .build();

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

    @RestController
    static class StorageFailureController {
        @GetMapping("/trace-test/storage-failure")
        public void storageFailure() {
            throw new StorageProcessingException("private-storage-message", new IOException("private-storage-cause"));
        }
    }
}
