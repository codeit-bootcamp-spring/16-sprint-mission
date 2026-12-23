package com.sprint.mission.discodeit.config.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.util.UUID;

/**
 * 하나의 HTTP 요청에서 발생한 로그를 응답 헤더의 요청 ID로 추적할 수 있게 한다.
 * 요청 속성은 같은 요청의 재디스패치 동안 유지되고, MDC는 현재 스레드에만 적용된다.
 */
@Component
public class MDCLoggingInterceptor implements AsyncHandlerInterceptor {

    // 클라이언트가 오류를 문의할 때 서버 로그와 대조할 수 있는 응답 헤더다.
    private static final String REQUEST_ID_HEADER = "Discodeit-Request-ID";

    // 다른 인터셉터가 사용하는 요청 속성과 이름이 겹치지 않도록 클래스명을 포함한다.
    private static final String REQUEST_ID_ATTRIBUTE = MDCLoggingInterceptor.class.getName() + ".requestId";

    // logback-spring.xml의 %X 패턴과 동일한 키를 등록과 정리에 함께 사용한다.
    private static final String REQUEST_ID = "requestId";
    private static final String REQUEST_URL = "requestUrl";
    private static final String REQUEST_METHOD = "requestMethod";

    /**
     * 컨트롤러 호출 전에 응답 헤더와 MDC를 설정한다.
     * 이후 요청 검증이나 서비스 처리에서 예외가 발생해도 같은 ID로 로그를 찾을 수 있다.
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 최초 요청에는 서버가 UUID를 발급한다. 비동기 재디스패치에는 기존 ID를 재사용한다.
        String requestId = (String) request.getAttribute(REQUEST_ID_ATTRIBUTE);
        if (requestId == null) {
            requestId = UUID.randomUUID().toString();
            request.setAttribute(REQUEST_ID_ATTRIBUTE, requestId);
        }

        // 2. 응답이 전송되기 전에 헤더를 설정한다. 다시 호출되어도 헤더 값은 하나만 유지한다.
        response.setHeader(REQUEST_ID_HEADER, requestId);

        // 3. 같은 스레드에서 실행되는 컨트롤러와 서비스의 로그에 요청 정보를 제공한다.
        // getRequestURL()은 쿼리 문자열을 제외하므로 쿼리 파라미터 값은 로그에 남지 않는다.
        MDC.put(REQUEST_ID, requestId);
        MDC.put(REQUEST_URL, request.getRequestURL().toString());
        MDC.put(REQUEST_METHOD, request.getMethod());

        // 4. 다음 인터셉터와 컨트롤러가 요청을 계속 처리하도록 한다.
        return true;
    }

    /** 정상 응답과 예외 처리 모두 완료된 뒤 다음 요청에 이전 로그 정보가 섞이지 않도록 한다. */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        removeRequestContext();
    }

    /**
     * 비동기 처리가 시작되면 응답이 끝나기 전에 원래 스레드가 풀로 반환된다.
     * 이때도 MDC를 정리하고, 재디스패치된 스레드에서는 preHandle이 요청 정보를 다시 등록한다.
     */
    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response,
                                               Object handler) {
        removeRequestContext();
    }

    private void removeRequestContext() {
        // MDC.clear()로 다른 구성 요소의 추적 정보까지 지우지 않도록 등록한 키만 제거한다.
        MDC.remove(REQUEST_ID);
        MDC.remove(REQUEST_URL);
        MDC.remove(REQUEST_METHOD);
    }
}
