package com.sprint.mission.discodeit.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

// 애플리케이션 클래스에 두면 @DataJpaTest에도 적용되어 테스트 클래스의 @EnableJpaAuditing과 충돌한다
@Configuration
@EnableJpaAuditing(modifyOnCreate = false)
public class JpaAuditingConfig {
}
