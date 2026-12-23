package com.sprint.mission.discodeit.config.web;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring Boot의 MVC 자동 설정을 유지하면서 요청 로깅 인터셉터를 추가한다.
 * 개별 컨트롤러에서 요청 ID를 직접 생성하지 않아도 같은 로깅 규칙이 적용된다.
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    // @Component로 등록한 인터셉터를 Lombok이 생성한 생성자를 통해 주입받는다.
    private final MDCLoggingInterceptor mdcLoggingInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 경로를 별도로 제한하지 않아 Spring MVC가 매핑한 요청에 공통으로 적용된다.
        registry.addInterceptor(mdcLoggingInterceptor);
    }
}
