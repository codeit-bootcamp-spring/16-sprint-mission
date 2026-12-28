package com.sprint.mission.discodeit.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class MDCLoggingInterceptorTest {

    private final MDCLoggingInterceptor interceptor = new MDCLoggingInterceptor();
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private final Object handler = new Object();

    @BeforeEach
    void setUp() {
        MDC.clear();
        request = new MockHttpServletRequest("GET", "/api/users");
        response = new MockHttpServletResponse();
    }

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    @DisplayName("요청 정보를 MDC에 기록하고 같은 UUID를 응답 헤더에 설정한다")
    void preHandleSetsRequestContextAndResponseHeader() {
        boolean result = interceptor.preHandle(request, response, handler);

        String requestId = MDC.get("requestId");
        assertThat(result).isTrue();
        assertThat(requestId).isNotBlank();
        assertThat(UUID.fromString(requestId).toString()).isEqualTo(requestId);
        assertThat(response.getHeader("Discodeit-Request-ID")).isEqualTo(requestId);
        assertThat(MDC.get("requestMethod")).isEqualTo("GET");
        assertThat(MDC.get("requestUrl")).isEqualTo("/api/users");
    }

    @Test
    @DisplayName("다른 요청은 새로운 ID와 해당 요청의 메서드·경로를 사용한다")
    void nextRequestUsesNewIdAndItsOwnContext() {
        interceptor.preHandle(request, response, handler);
        String firstId = MDC.get("requestId");
        interceptor.afterCompletion(request, response, handler, null);

        MockHttpServletRequest nextRequest = new MockHttpServletRequest("PATCH", "/api/messages/123");
        MockHttpServletResponse nextResponse = new MockHttpServletResponse();
        interceptor.preHandle(nextRequest, nextResponse, handler);

        assertThat(MDC.get("requestId")).isNotEqualTo(firstId);
        assertThat(MDC.get("requestMethod")).isEqualTo("PATCH");
        assertThat(MDC.get("requestUrl")).isEqualTo("/api/messages/123");
        assertThat(nextResponse.getHeader("Discodeit-Request-ID")).isEqualTo(MDC.get("requestId"));
    }

    @Test
    @DisplayName("요청 경로는 쿼리 문자열을 제외하고 기록한다")
    void preHandleExcludesQueryString() {
        request.setQueryString("page=2&size=10");

        interceptor.preHandle(request, response, handler);

        assertThat(MDC.get("requestUrl")).isEqualTo("/api/users");
    }

    @Test
    @DisplayName("클라이언트가 ID를 보내도 서버에서 새로운 UUID를 생성한다")
    void preHandleGeneratesIdInsteadOfReusingIncomingHeader() {
        String incomingId = UUID.randomUUID().toString();
        request.addHeader("Discodeit-Request-ID", incomingId);

        interceptor.preHandle(request, response, handler);

        assertThat(MDC.get("requestId")).isNotEqualTo(incomingId);
        assertThat(response.getHeader("Discodeit-Request-ID")).isEqualTo(MDC.get("requestId"));
    }

    @Test
    @DisplayName("정상 종료 시 요청 MDC 값을 제거하고 다른 MDC 값은 유지한다")
    void afterCompletionRemovesRequestContext() {
        MDC.put("otherContext", "preserved");
        interceptor.preHandle(request, response, handler);

        interceptor.afterCompletion(request, response, handler, null);

        assertThat(MDC.get("requestId")).isNull();
        assertThat(MDC.get("requestMethod")).isNull();
        assertThat(MDC.get("requestUrl")).isNull();
        assertThat(MDC.get("otherContext")).isEqualTo("preserved");
    }

    @Test
    @DisplayName("예외 종료 시에도 요청 MDC 값을 제거한다")
    void afterCompletionRemovesRequestContextOnException() {
        interceptor.preHandle(request, response, handler);

        interceptor.afterCompletion(request, response, handler, new IllegalStateException("failure"));

        assertThat(MDC.get("requestId")).isNull();
        assertThat(MDC.get("requestMethod")).isNull();
        assertThat(MDC.get("requestUrl")).isNull();
    }
}
