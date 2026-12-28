package com.sprint.mission.discodeit.sprint7.exception;

import com.sprint.mission.discodeit.exception.StorageProcessingException;
import com.sprint.mission.discodeit.storage.LocalBinaryContentStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StorageProcessingExceptionTest {
    @TempDir
    Path directory;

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
}
