package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.repository.file.FileBinaryContentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class BinaryContentDeletionRecoveryTest {
    @TempDir Path directory;

    @Test
    void failedRawDeletionPreservesMetadataAndCanBeRetriedAfterReload() throws Exception {
        var repository = new FileBinaryContentRepository(directory);
        var file = new BinaryContent("test.png", "image/png", new byte[]{1, 2});
        repository.save(file);
        Path raw = repository.findFilePathById(file.getId()).orElseThrow();
        Files.delete(raw);
        Files.createDirectory(raw);
        Path obstruction = Files.writeString(raw.resolve("blocked"), "blocked");

        assertThrows(IllegalStateException.class, () -> repository.deleteById(file.getId()));
        assertTrue(Files.exists(directory.resolve(file.getId() + ".meta")));

        Files.delete(obstruction);
        Files.delete(raw);
        Files.write(raw, new byte[]{1, 2});
        var reloaded = new FileBinaryContentRepository(directory);
        assertTrue(reloaded.deleteById(file.getId()));
        assertFalse(Files.exists(raw));
        assertFalse(reloaded.existsById(file.getId()));
        assertFalse(reloaded.deleteById(file.getId()));
    }

    @Test
    void retryFinishesMetadataCleanupWhenRawFileIsAlreadyGone() throws Exception {
        var repository = new FileBinaryContentRepository(directory);
        var file = new BinaryContent("test.txt", "text/plain", new byte[]{1});
        repository.save(file);
        Files.delete(repository.findFilePathById(file.getId()).orElseThrow());

        assertTrue(repository.deleteById(file.getId()));
        assertFalse(repository.existsById(file.getId()));
    }
}
