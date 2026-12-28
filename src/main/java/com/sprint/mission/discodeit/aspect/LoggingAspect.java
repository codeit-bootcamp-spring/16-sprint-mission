package com.sprint.mission.discodeit.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    @Around("execution(public * com.sprint.mission.discodeit.service..*.*(..))")
    public Object logExecution(ProceedingJoinPoint joinPoint)
            throws Throwable {

        String method = joinPoint.getSignature().toShortString();
        long start = System.nanoTime();

        try {
            return joinPoint.proceed();
        } finally {
            long duration = (System.nanoTime() - start) / 1_000_000;
            log.debug("{} 실행 시간 = {}ms", method, duration);
        }
    }
}
