package com.sprint.mission.discodeit.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

// 엔티티의 생성 시각(@CreatedDate)과 수정 시각(@LastModifiedDate)을 자동으로 기록하도록 JPA Auditing을 활성화한다.
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
