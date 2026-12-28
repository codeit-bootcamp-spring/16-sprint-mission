package com.sprint.mission.discodeit.aop;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Slf4j
@Aspect
//@Component // 요청 로깅은 MDCLoggingInterceptor로 대체하므로 일시적으로 빈 등록 해제
public class ApiLoggingAspect {
    @Around("execution(* com.sprint.mission.discodeit.controller..*(..))")
    public Object logApi(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().toShortString();

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletResponse response = (attributes != null) ? attributes.getResponse() : null;

        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;
            int status = (response != null) ? response.getStatus() : 200;

            log.info("[API] 요청 완료 - handler={}, status={}, duration={}ms", methodName, status, duration);
            return result;

        } catch (Throwable e) {
            long duration = System.currentTimeMillis() - startTime;
            log.debug("[API] 요청 실패 - handler={}, exception={}, message={}, duration={}ms",
                    methodName, e.getClass().getSimpleName(), e.getMessage(), duration);
            throw e;
        }
    }
}
