package com.sprint.mission.discodeit.storage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
public class LocalBinaryContentStorage {

    private final Path directory;

    public LocalBinaryContentStorage(@Value("${discodeit.storage.directory}") Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    public void store(UUID id, byte[] data) {
        Path file = directory.resolve(id.toString());
        try {
            Files.createDirectories(directory);
            Files.createFile(file);
        } catch (IOException exception) {
            throw new IllegalStateException("바이너리 파일을 만들 수 없습니다: " + id, exception);
        }

        try {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status == STATUS_ROLLED_BACK) {
                        delete(file);
                    }
                }
            });
            Files.write(file, data);
        } catch (IOException | RuntimeException exception) {
            delete(file);
            throw new IllegalStateException("바이너리 파일을 저장할 수 없습니다: " + id, exception);
        }
    }

    public Resource load(UUID id) {
        Path file = directory.resolve(id.toString());
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new IllegalStateException("바이너리 파일을 읽을 수 없습니다: " + id);
        }
        return new FileSystemResource(file);
    }

    public void deleteAfterCommit(List<UUID> ids) {
        if (ids.isEmpty()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ids.forEach(id -> delete(directory.resolve(id.toString())));
            }
        });
    }

    private void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            log.error("바이너리 파일을 정리하지 못했습니다: {}", file.getFileName(), exception);
        }
    }
}
