package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
public class LocalBinaryContentStorage implements BinaryContentStorage {

    private final Path directory;

    public LocalBinaryContentStorage(@Value("${discodeit.storage.directory}") Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            throw new IllegalStateException("바이너리 저장 디렉터리를 만들 수 없습니다.", exception);
        }
    }

    @Override
    public UUID put(UUID id, byte[] data) {
        Path file = resolvePath(id);
        try {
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
            return id;
        } catch (IOException | RuntimeException exception) {
            delete(file);
            throw new IllegalStateException("바이너리 파일을 저장할 수 없습니다: " + id, exception);
        }
    }

    @Override
    public InputStream get(UUID id) {
        try {
            return load(id).getInputStream();
        } catch (IOException exception) {
            throw new IllegalStateException("바이너리 파일을 읽을 수 없습니다: " + id, exception);
        }
    }

    @Override
    public ResponseEntity<Resource> download(BinaryContentDto content) {
        Resource resource = load(content.id());
        boolean previewImage = Set.of("image/png", "image/jpeg", "image/gif", "image/webp")
                .contains(content.contentType());
        ContentDisposition disposition = (previewImage
                ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(content.fileName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.contentType()))
                .contentLength(content.size())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    private Resource load(UUID id) {
        Path file = resolvePath(id);
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new IllegalStateException("바이너리 파일을 읽을 수 없습니다: " + id);
        }
        return new FileSystemResource(file);
    }

    @Override
    public void deleteAfterCommit(List<UUID> ids) {
        if (ids.isEmpty()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                ids.forEach(id -> delete(resolvePath(id)));
            }
        });
    }

    private Path resolvePath(UUID id) {
        return directory.resolve(id.toString());
    }

    private void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            log.error("바이너리 파일을 정리하지 못했습니다: {}", file.getFileName(), exception);
        }
    }
}
