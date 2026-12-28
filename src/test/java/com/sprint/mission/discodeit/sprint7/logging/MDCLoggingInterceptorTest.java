package com.sprint.mission.discodeit.sprint7.logging;

import com.sprint.mission.discodeit.config.MDCLoggingInterceptor;
import com.sprint.mission.discodeit.controller.UserController;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@ActiveProfiles("test")
class MDCLoggingInterceptorTest {

    @Autowired private MockMvc mvc;
    @Autowired private MDCLoggingInterceptor interceptor;
    @MockitoBean private UserService users;
    @MockitoBean private UserStatusService statuses;

    @Test
    void successiveRequestsUseDistinctIdsAndClearMdc() throws Exception {
        var id = UUID.randomUUID();
        String path = "/api/users/" + id;
        willAnswer(invocation -> {
            assertThat(MDC.get("requestMethod")).isEqualTo("DELETE");
            assertThat(MDC.get("requestUrl")).isEqualTo(path);
            assertThat(MDC.get("traceId")).isNotBlank();
            return null;
        }).given(users).delete(id);

        var response = mvc.perform(delete(path + "?source=test"))
                .andExpect(status().isNoContent()).andReturn().getResponse();
        var requestId = response.getHeader("Discodeit-Request-ID");
        assertThat(UUID.fromString(requestId).version()).isEqualTo(4);
        assertThat(response.getHeader("X-Trace-Id")).isEqualTo(requestId);
        assertMdcCleared();

        mvc.perform(delete("/api/users/{id}", UUID.randomUUID()))
                .andExpect(status().isNoContent())
                .andExpect(header().exists("Discodeit-Request-ID"))
                .andExpect(result -> assertThat(result.getResponse().getHeader("Discodeit-Request-ID"))
                        .isNotEqualTo(requestId));
        assertMdcCleared();
    }

    @Test
    void errorBodyAndHeadersShareTraceIdAndClearMdc() throws Exception {
        var id = UUID.randomUUID();
        willThrow(new UserNotFoundException(id)).given(users).delete(id);

        var result = mvc.perform(delete("/api/users/{id}", id))
                .andExpect(status().isNotFound()).andReturn();
        String requestId = result.getResponse().getHeader("Discodeit-Request-ID");
        assertThat(requestId).isNotBlank();
        assertThat(result.getResponse().getHeader("X-Trace-Id")).isEqualTo(requestId);
        jsonPath("$.traceId").value(requestId).match(result);
        assertMdcCleared();
    }

    @Test
    void asyncRedispatchWithoutFilterReusesFallbackIdAndCleansUp() {
        var request = new MockHttpServletRequest("GET", "/api/users");
        var response = new MockHttpServletResponse();
        var handler = new Object();
        interceptor.preHandle(request, response, handler);
        String id = response.getHeader("Discodeit-Request-ID");
        assertThat(id).isNotBlank();
        assertThat(MDC.get("traceId")).isEqualTo(id);
        interceptor.afterConcurrentHandlingStarted(request, response, handler);
        assertMdcCleared();

        interceptor.preHandle(request, response, handler);
        assertThat(MDC.get("traceId")).isEqualTo(id);
        interceptor.afterCompletion(request, response, handler, null);
        assertMdcCleared();
    }

    private void assertMdcCleared() {
        assertThat(MDC.get("traceId")).isNull();
        assertThat(MDC.get("requestMethod")).isNull();
        assertThat(MDC.get("requestUrl")).isNull();
    }
}
