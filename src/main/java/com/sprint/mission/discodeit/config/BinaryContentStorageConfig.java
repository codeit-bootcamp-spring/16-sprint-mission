package com.sprint.mission.discodeit.config;

import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import com.sprint.mission.discodeit.storage.LocalBinaryContentStorage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

// 바이너리 콘텐츠 저장소의 Bean 등록을 담당하는 설정 클래스
@Configuration
public class BinaryContentStorageConfig {

    // 저장소 유형이 local인 경우에만 로컬 저장소를 Bean으로 등록한다.
    @Bean
    @ConditionalOnProperty(
            prefix = "discodeit.storage",
            name = "type",
            havingValue = "local"
    )
    public BinaryContentStorage binaryContentStorage(
            @Value("${discodeit.storage.local.root-path}")
            String rootPath) {

        // YAML에서 전달받은 문자열 경로를 Path 객체로 변환하고,
        // LocalBinaryContentStorage 객체를 생성하여 반환한다.
        return new LocalBinaryContentStorage(Path.of(rootPath));
    }
}
