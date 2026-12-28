package com.sprint.mission.discodeit.interceptor;


import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Slf4j
@Component
public class MDCLoggingInterceptor implements HandlerInterceptor {

    public static final String REQUEST_ID = "requestId";
    public static final String REQUEST_METHOD = "requestMethod";
    public static final String REQUEST_URL = "requestUrl";
    public static final String HEADER_REQUEST_ID = "Discodeit-Request-ID";
    private static final String START_TIME_ATTR = "requestStartTime";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        long startTime = System.currentTimeMillis();
        request.setAttribute(START_TIME_ATTR, startTime);

        String requestId = UUID.randomUUID().toString();
        String method = request.getMethod();
        String uri = request.getRequestURI();

        MDC.put(REQUEST_ID, requestId);
        MDC.put(REQUEST_METHOD, method);
        MDC.put(REQUEST_URL, uri);

        response.setHeader(HEADER_REQUEST_ID, requestId);

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        try {
            Long startTime = (Long) request.getAttribute(START_TIME_ATTR);
            long duration = (startTime != null) ? System.currentTimeMillis() - startTime : 0L;
            int status = response.getStatus();
            String handlerName = getHandlerName(handler);

            if (ex != null) {
                log.debug("[API] 요청 실패 - handler={}, status={}, exception={}, message={}, duration={}ms",
                        handlerName, status, ex.getClass().getSimpleName(), ex.getMessage(), duration);
            } else {
                log.info("[API] 요청 완료 - handler={}, status={}, duration={}ms",
                        handlerName, status, duration);
            }
        } finally {
            MDC.clear();
        }
    }

    private String getHandlerName(Object handler) {
        if (handler instanceof HandlerMethod handlerMethod) {
            return handlerMethod.getBeanType().getSimpleName() + "." + handlerMethod.getMethod().getName() + "(..)";
        }
        return handler.toString();
    }
}