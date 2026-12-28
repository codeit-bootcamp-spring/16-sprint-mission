package com.sprint.mission.discodeit.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.util.UUID;

@Component
public class MDCLoggingInterceptor implements AsyncHandlerInterceptor {

    private static final String FALLBACK_ID = MDCLoggingInterceptor.class.getName() + ".fallbackId";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String traceId = MDC.get("traceId");
        if (traceId == null) {
            // Reuse the fallback ID on async redispatch when TraceIdFilter is absent.
            traceId = (String) request.getAttribute(FALLBACK_ID);
            if (traceId == null) {
                traceId = UUID.randomUUID().toString();
                request.setAttribute(FALLBACK_ID, traceId);
            }
            MDC.put("traceId", traceId);
        }

        MDC.put("requestMethod", request.getMethod());
        MDC.put("requestUrl", request.getRequestURI());
        response.setHeader("Discodeit-Request-ID", traceId);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        clearRequestMdc(request);
    }

    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response,
                                               Object handler) {
        clearRequestMdc(request);
    }

    private void clearRequestMdc(HttpServletRequest request) {
        MDC.remove("requestMethod");
        MDC.remove("requestUrl");
        if (request.getAttribute(FALLBACK_ID) != null) {
            MDC.remove("traceId");
        }
    }
}
