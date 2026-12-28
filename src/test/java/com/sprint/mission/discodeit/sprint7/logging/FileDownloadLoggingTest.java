package com.sprint.mission.discodeit.sprint7.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sprint.mission.discodeit.config.MDCLoggingInterceptor;
import com.sprint.mission.discodeit.filter.TraceIdFilter;
import org.slf4j.LoggerFactory;

import com.sprint.mission.discodeit.controller.BinaryContentController;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.basic.BasicBinaryContentService;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.storage.LocalBinaryContentStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class FileDownloadLoggingTest {
    private final BinaryContentRepository repository = mock(BinaryContentRepository.class);
    @TempDir
    Path directory;

    @Test
    void logsDownloadPathAndTraceIdOnlyWhenResponseIsReady() throws Exception {
        byte[] bytes = {1, 2, 3};
        var file = new BinaryContent("active.html", "text/html", bytes.length);
        Files.write(directory.resolve(file.getId().toString()), bytes);
        when(repository.findMetadataById(file.getId())).thenReturn(Optional.of(BinaryContentMetadata.from(file)));
        var storage = new LocalBinaryContentStorage(directory);
        var mapper = new BinaryContentMapperImpl();
        var service = new BasicBinaryContentService(repository, storage, mapper);
        var mvc = standaloneSetup(new BinaryContentController(service, mapper, storage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new TraceIdFilter())
                .addInterceptors(new MDCLoggingInterceptor()).build();

        var logger = (Logger) LoggerFactory.getLogger(BinaryContentController.class);
        var logs = new ListAppender<ILoggingEvent>();
        logs.start();
        logger.addAppender(logs);
        try {
            var response = mvc.perform(get("/api/binaryContents/{id}/download", file.getId()))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andExpect(content().bytes(bytes)).andReturn().getResponse();
            var success = logs.list.stream().filter(event -> event.getFormattedMessage()
                    .contains("파일 다운로드 응답 준비"))
                    .findFirst().orElseThrow();
            org.junit.jupiter.api.Assertions.assertEquals(response.getHeader("X-Trace-Id"),
                    success.getMDCPropertyMap().get("traceId"));
            assertEquals("GET", success.getMDCPropertyMap().get("requestMethod"));
            assertEquals("/api/binaryContents/" + file.getId() + "/download", success.getMDCPropertyMap().get("requestUrl"));
            assertFalse(success.getFormattedMessage().contains("method="));
            assertFalse(success.getFormattedMessage().contains("path="));

            logs.list.clear();
            Files.delete(directory.resolve(file.getId().toString()));
            mvc.perform(get("/api/binaryContents/{id}/download", file.getId()))
                    .andExpect(status().isNotFound());
            org.junit.jupiter.api.Assertions.assertFalse(logs.list.stream().anyMatch(event ->
                    event.getFormattedMessage().contains("파일 다운로드 응답 준비")));
        } finally {
            logger.detachAppender(logs);
            logs.stop();
        }
    }
}
