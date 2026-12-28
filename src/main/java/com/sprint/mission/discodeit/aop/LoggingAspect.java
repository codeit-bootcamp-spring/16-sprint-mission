package com.sprint.mission.discodeit.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

import lombok.extern.slf4j.Slf4j;

@Slf4j          // Lombok이 log.debug()에서 사용할 log 필드를 만들어줌
@Aspect         // 해당 클래스에 메서드 호출 전후에 실행할 공통 동작이 있음을 알려줌
@Component
@Order(0)       // 트랜잭션 시작 전부터 커밋이 끝난 뒤 까지 시간을 재기 위해 사용 // (트랜잭션과의 순서를 정하기위해서)
public class LoggingAspect {

    // service.. => service 패키지와 그 하위 패키지의 모든 public 메서드에 적용한다.
    // 첫 번재 * 는 모든 반환 타입, 마지막 *.*은 모든 클래스의 모든 메서드 이름을 뜻함
    // (..)는 파라미터의 개수와 타입에 상관없이 적용한다는 의미
    @Around("execution(public * com.sprint.mission.discodeit.service..*.*(..))")
    // joinPoint에는 원래 호추랗려던 메서드의 정보가 담겨 있음
    // ex) 사용자 생성 요청 -> BasicUserService.create(...)
    public Object logExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        // getSignature() : 호출된 메서드의 이름, 선언 타입, 파라미터 타입 같은 정보를 가져옴
        // toShortString() : 짧은 문자열로 변환
        String methodName = joinPoint.getSignature().toShortString();

        // 메서드가 실행되기 전 시간 측정
        long start = System.nanoTime();
        // 메서드가 실행되기 전 시작 로그 남기기
        log.debug("{} 시작", methodName);

        try {
            // proceed : 실제 서비스 메서드가 실행됨
            // ex) create()가 UserDto를 반환하면 그 값을 원래 호출한 컨트롤러한테 돌려줌
            return joinPoint.proceed();
        } finally {
            // 현재 시점에서 시작 시점을 빼고 나노초를 밀리초로 변경
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            // 반환값이나 예외가 컨트롤러 쪽으로 전달되기 전에 실행 시간을 기록함
            log.debug("{} 실행 시간={}ms", methodName, durationMs);
        }
    }
}