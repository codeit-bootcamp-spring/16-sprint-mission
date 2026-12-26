package com.sprint.mission.discodeit;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sprint.mission.discodeit.filter.TraceIdFilter;
import org.slf4j.LoggerFactory;

import com.sprint.mission.discodeit.controller.BinaryContentController;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler;
import com.sprint.mission.discodeit.exception.StorageProcessingException;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.basic.BasicBinaryContentService;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.storage.LocalBinaryContentStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class BinaryContentStreamingTest {
    private final BinaryContentRepository repository = mock(BinaryContentRepository.class);
    @TempDir
    Path directory;

    @Test
    void storesAndDeletesFileWithoutTransaction() throws Exception {
        var storage = new LocalBinaryContentStorage(directory);
        var id = UUID.randomUUID();
        byte[] bytes = {1, 2, 3};
        Path path = directory.resolve(id.toString());

        assertEquals(id, storage.put(id, bytes));
        assertArrayEquals(bytes, Files.readAllBytes(path));
        try (var entries = Files.list(directory)) {
            assertEquals(List.of(path), entries.toList());
        }

        storage.deleteAfterCommit(List.of(id));
        assertFalse(Files.exists(path));
    }

    @Test
    void duplicatePutPreservesOriginalFileAndRemovesTemporaryFile() throws Exception {
        var storage = new LocalBinaryContentStorage(directory);
        var id = UUID.randomUUID();
        byte[] original = {1, 2, 3};
        storage.put(id, original);

        var exception = assertThrows(StorageProcessingException.class, () -> storage.put(id, new byte[]{4}));
        assertInstanceOf(FileAlreadyExistsException.class, exception.getCause());
        Path path = directory.resolve(id.toString());
        assertArrayEquals(original, Files.readAllBytes(path));
        try (var entries = Files.list(directory)) {
            assertEquals(List.of(path), entries.toList());
        }
    }

    @Test
    void failedWriteRemovesTemporaryFileAndAllowsRetry() throws Exception {
        var storage = new LocalBinaryContentStorage(directory);
        var id = UUID.randomUUID();

        assertThrows(StorageProcessingException.class, () -> storage.put(id, null));
        try (var entries = Files.list(directory)) {
            assertEquals(List.of(), entries.toList());
        }

        byte[] bytes = {1, 2, 3};
        assertEquals(id, storage.put(id, bytes));
        assertArrayEquals(bytes, Files.readAllBytes(directory.resolve(id.toString())));
    }

    @Test
    void metadataUsesProjectionAndPreservesRequestedOrder() {
        var storage = mock(LocalBinaryContentStorage.class);
        var service = new BasicBinaryContentService(repository, storage, new BinaryContentMapperImpl());
        var file = new BinaryContent("first.png", "image/png", 1);
        var second = new BinaryContent("second.txt", "text/plain", 1);
        var missing = UUID.randomUUID();
        var firstMetadata = BinaryContentMetadata.from(file);
        var secondMetadata = BinaryContentMetadata.from(second);
        when(repository.findMetadataById(file.getId())).thenReturn(Optional.of(firstMetadata));
        when(repository.findAllMetadataByIds(List.of(file.getId(), missing, second.getId())))
                .thenReturn(List.of(secondMetadata, firstMetadata));

        assertEquals(firstMetadata, service.findMetadataById(file.getId()));
        assertEquals(List.of(firstMetadata, secondMetadata),
                service.findAllMetadataByIdIn(List.of(file.getId(), missing, second.getId(), file.getId())));
        verify(repository, never()).findById(any());
        verifyNoInteractions(storage);
    }

    @Test
    void downloadsOriginalBytesWithSafeContentDispositionAndMissingFileReturns404() throws Exception {
        byte[] bytes = {1, 2, 3};
        var file = new BinaryContent("active.html", "text/html", bytes.length);
        Files.write(directory.resolve(file.getId().toString()), bytes);
        when(repository.findMetadataById(file.getId())).thenReturn(Optional.of(BinaryContentMetadata.from(file)));
        var storage = new LocalBinaryContentStorage(directory);
        var mapper = new BinaryContentMapperImpl();
        var service = new BasicBinaryContentService(repository, storage, mapper);
        var mvc = standaloneSetup(new BinaryContentController(service, mapper, storage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new TraceIdFilter()).build();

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
                    .contains("method=GET path=/api/binaryContents/" + file.getId() + "/download"))
                    .findFirst().orElseThrow();
            org.junit.jupiter.api.Assertions.assertEquals(response.getHeader("X-Trace-Id"),
                    success.getMDCPropertyMap().get("traceId"));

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
