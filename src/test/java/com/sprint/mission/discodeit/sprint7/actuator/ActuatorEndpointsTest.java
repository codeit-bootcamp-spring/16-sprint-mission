package com.sprint.mission.discodeit.sprint7.actuator;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:discodeit_actuator;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH"
)
@ActiveProfiles("test")
class ActuatorEndpointsTest {

    @LocalServerPort
    int port;

    @Autowired
    Environment environment;

    @Test
    void exposesMonitoringEndpointsAndActiveProfileSettings() throws Exception {
        var client = HttpClient.newHttpClient();
        JsonNode info = get(client, "info");
        assertEquals("Discodeit", info.at("/app/name").asString());
        assertEquals("1.7.0", info.at("/app/version").asString());
        assertEquals("17", info.at("/app/java-version").asString());
        assertEquals("4.1.1", info.at("/app/spring-boot-version").asString());
        assertSetting(info, "/datasource/url", "spring.datasource.url");
        assertTrue(info.at("/datasource/url").asString().startsWith("jdbc:h2:mem:"));
        assertEquals("org.h2.Driver", info.at("/datasource/driver-class-name").asString());
        assertSetting(info, "/jpa/ddl-auto", "spring.jpa.hibernate.ddl-auto");
        assertSetting(info, "/storage/type", "discodeit.storage.type");
        assertEquals("build/test-binary-storage", info.at("/storage/path").asString());
        assertSetting(info, "/multipart/max-file-size", "spring.servlet.multipart.max-file-size");
        assertSetting(info, "/multipart/max-request-size", "spring.servlet.multipart.max-request-size");

        assertTrue(get(client, "metrics").path("names").isArray());
        assertEquals("UP", get(client, "health").path("status").asString());
        assertEquals("INFO", get(client, "loggers").at("/loggers/ROOT/effectiveLevel").asString());
    }

    private void assertSetting(JsonNode info, String pointer, String property) {
        assertEquals(environment.getRequiredProperty(property), info.at(pointer).asString());
    }

    private JsonNode get(HttpClient client, String endpoint) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/actuator/" + endpoint))
                .build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), endpoint);
        return JsonMapper.builder().build().readTree(response.body());
    }
}
