package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.exception.StorageProcessingException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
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
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "discodeit.storage", name = "type", havingValue = "local")
public class LocalBinaryContentStorage implements BinaryContentStorage {

    private final Path root;

    public LocalBinaryContentStorage(@Value("${discodeit.storage.local.root-path}") Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException exception) {
            throw new StorageProcessingException("바이너리 저장 디렉터리를 만들 수 없습니다.", exception);
        }
    }

    @Override
    public UUID put(UUID id, byte[] data) {
        Path file = resolvePath(id);
        Path stagingFile = file.resolveSibling(id + ".part");
        try {
            // Reserve this ID before publishing without exposing a partial final file.
            Files.createFile(stagingFile);
        } catch (IOException exception) {
            throw new StorageProcessingException("바이너리 파일을 만들 수 없습니다: " + id, exception);
        }

        boolean published = false;
        try {
            if (!Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) {
                throw new FileAlreadyExistsException(file.toString());
            }
            Files.write(stagingFile, data);
            Files.move(stagingFile, file, StandardCopyOption.ATOMIC_MOVE);
            published = true;

            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        if (status == STATUS_ROLLED_BACK) {
                            delete(file);
                        }
                    }
                });
            }
            return id;
        } catch (IOException | RuntimeException exception) {
            if (published) {
                delete(file);
            }
            throw new StorageProcessingException("바이너리 파일을 저장할 수 없습니다: " + id, exception);
        } finally {
            if (!published) {
                delete(stagingFile);
            }
        }
    }

    @Override
    public InputStream get(UUID id) {
        try {
            return Files.newInputStream(resolvePath(id));
        } catch (NoSuchFileException exception) {
            throw new ResourceNotFoundException("바이너리 파일을 찾을 수 없습니다: " + id);
        } catch (IOException exception) {
            throw new StorageProcessingException("바이너리 파일을 읽을 수 없습니다: " + id, exception);
        }
    }

    @Override
    public ResponseEntity<Resource> download(BinaryContentDto content) {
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
                .body(new InputStreamResource(get(content.id())));
    }

    @Override
    public void deleteAfterCommit(List<UUID> ids) {
        if (ids.isEmpty()) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            ids.forEach(id -> delete(resolvePath(id)));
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
        return root.resolve(id.toString());
    }

    private void delete(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            log.error("바이너리 파일을 정리하지 못했습니다: {}", file.getFileName(), exception);
        }
    }
}
