
package com.sprint.mission.discodeit.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MDCLoggingInterceptorTest {

  private final MDCLoggingInterceptor interceptor =
      new MDCLoggingInterceptor();

  @AfterEach
  void clear() {
    MDC.clear();
  }

  @Test
  void 요청정보가MDC와응답헤더에설정된다() throws Exception {
    MockHttpServletRequest request =
        new MockHttpServletRequest("GET", "/api/users");

    MockHttpServletResponse response =
        new MockHttpServletResponse();

    boolean result = interceptor.preHandle(
        request,
        response,
        new Object()
    );

    assertThat(result).isTrue();
    assertThat(MDC.get("requestMethod")).isEqualTo("GET");
    assertThat(MDC.get("requestUrl")).isEqualTo("/api/users");

    String requestId = response.getHeader(
        "Discodeit-Request-ID"
    );

    assertThat(requestId).isNotBlank();
    assertThat(UUID.fromString(requestId)).isNotNull();
    assertThat(MDC.get("requestId")).isEqualTo(requestId);
  }

  @Test
  void 요청완료후MDC를정리한다() throws Exception {
    MockHttpServletRequest request =
        new MockHttpServletRequest("POST", "/api/users");

    MockHttpServletResponse response =
        new MockHttpServletResponse();

    Object handler = new Object();

    interceptor.preHandle(request, response, handler);
    interceptor.afterCompletion(
        request,
        response,
        handler,
        null
    );

    assertThat(MDC.get("requestId")).isNull();
    assertThat(MDC.get("requestMethod")).isNull();
    assertThat(MDC.get("requestUrl")).isNull();
  }

  @Test
  void 요청마다다른ID가생성된다() throws Exception {
    MockHttpServletRequest request =
        new MockHttpServletRequest("GET", "/api/users");

    MockHttpServletResponse first =
        new MockHttpServletResponse();

    MockHttpServletResponse second =
        new MockHttpServletResponse();

    interceptor.preHandle(request, first, new Object());
    interceptor.preHandle(request, second, new Object());

    assertThat(first.getHeader("Discodeit-Request-ID"))
        .isNotEqualTo(
            second.getHeader("Discodeit-Request-ID")
        );
  }
}
