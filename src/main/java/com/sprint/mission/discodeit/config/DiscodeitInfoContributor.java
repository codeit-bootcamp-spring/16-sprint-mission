package com.sprint.mission.discodeit.config;

import org.springframework.boot.SpringBootVersion;
import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.boot.info.BuildProperties;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public record DiscodeitInfoContributor(BuildProperties build, Environment environment)
        implements InfoContributor {

    @Override
    public void contribute(Info.Builder builder) {
        // 배포한 애플리케이션과 실행 환경의 실제 버전을 표시한다.
        builder.withDetail("app", Map.of(
                "name", "Discodeit",
                "version", build.getVersion(),
                "java-version", Runtime.version().feature(),
                "spring-boot-version", SpringBootVersion.getVersion()
        ));

        // JDBC URL에 포함될 수 있는 접속 계정과 쿼리 옵션은 공개하지 않는다.
        String url = environment.getRequiredProperty("spring.datasource.url")
                .split("[?;#]", 2)[0]
                .replaceFirst("//[^/]*@", "//");
        builder.withDetail("datasource", Map.of(
                "url", url,
                "driver-class-name", environment.getRequiredProperty("spring.datasource.driver-class-name")
        ));
    }
}
