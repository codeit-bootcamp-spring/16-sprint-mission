package com.sprint.mission.discodeit.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class DiscodeitInfoContributor implements InfoContributor {

  private final Environment environment;

  @Override
  public void contribute(Info.Builder builder) {
    Map<String, Object> datasource = new LinkedHashMap<>();
    datasource.put(
        "url",
        getProperty("spring.datasource.url")
    );
    datasource.put(
        "driverClassName",
        getProperty("spring.datasource.driver-class-name")
    );

    Map<String, Object> jpa = new LinkedHashMap<>();
    jpa.put(
        "ddlAuto",
        getProperty("spring.jpa.hibernate.ddl-auto")
    );

    Map<String, Object> storage = new LinkedHashMap<>();
    storage.put(
        "type",
        getProperty("discodeit.storage.type")
    );
    storage.put(
        "path",
        getProperty("discodeit.storage.local.root-path")
    );

    Map<String, Object> multipart = new LinkedHashMap<>();
    multipart.put(
        "maxFileSize",
        getProperty("spring.servlet.multipart.max-file-size")
    );
    multipart.put(
        "maxRequestSize",
        getProperty("spring.servlet.multipart.max-request-size")
    );

    builder.withDetail("datasource", datasource)
        .withDetail("jpa", jpa)
        .withDetail("storage", storage)
        .withDetail("multipart", multipart);
  }

  private String getProperty(String propertyName) {
    return environment.getProperty(
        propertyName,
        "not configured"
    );
  }
}