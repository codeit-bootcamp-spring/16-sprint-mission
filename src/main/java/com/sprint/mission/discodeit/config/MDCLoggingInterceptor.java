
package com.sprint.mission.discodeit.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.util.UUID;

@Component
public class MDCLoggingInterceptor implements AsyncHandlerInterceptor {

  private static final String REQUEST_ID_HEADER =
      "Discodeit-Request-ID";

  private static final String REQUEST_ID = "requestId";
  private static final String REQUEST_METHOD = "requestMethod";
  private static final String REQUEST_URL = "requestUrl";

  @Override
  public boolean preHandle(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler
  ) {
    String requestId = UUID.randomUUID().toString();

    MDC.put(REQUEST_ID, requestId);
    MDC.put(REQUEST_METHOD, request.getMethod());
    MDC.put(REQUEST_URL, request.getRequestURI());

    response.setHeader(REQUEST_ID_HEADER, requestId);

    return true;
  }

  @Override
  public void afterCompletion(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler,
      Exception exception
  ) {
    clearMdc();
  }

  @Override
  public void afterConcurrentHandlingStarted(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler
  ) {
    clearMdc();
  }

  private void clearMdc() {
    MDC.remove(REQUEST_ID);
    MDC.remove(REQUEST_METHOD);
    MDC.remove(REQUEST_URL);
  }
}
