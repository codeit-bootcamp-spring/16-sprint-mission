package com.sprint.mission.discodeit.storage.local;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "local")
public class LocalBinaryContentStorage implements BinaryContentStorage {

    private final Path root;

    public LocalBinaryContentStorage(@Value("${discodeit.storage.local.root-path}") Path root) {
        this.root = root;
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("파일 저장 폴더를 만들 수 없음", e);
        }
    }

    @Override
    public UUID put(UUID id, byte[] bytes) {
        Path target = resolvePath(id);

        try {
            Path temporaryFile = Files.createTempFile(root, "binary-content-", ".tmp");
            try {
                Files.write(temporaryFile, bytes);
                Files.move(temporaryFile, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temporaryFile);
            }
            return id;
        } catch (IOException e) {
            throw new UncheckedIOException("파일을 저장할 수 없음", e);
        }
    }

    @Override
    public InputStream get(UUID id) {
        try {
            return Files.newInputStream(resolvePath(id));
        } catch (NoSuchFileException e) {
            throw new ResourceNotFoundException("파일을 찾을 수 없음");
        } catch (IOException e) {
            throw new UncheckedIOException("파일을 읽을 수 없음", e);
        }
    }

    @Override
    public ResponseEntity<Resource> download(BinaryContentDto dto) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(dto.fileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.parseMediaType(dto.contentType()))
                .contentLength(dto.size()).body(new InputStreamResource(get(dto.id())));
    }

    private Path resolvePath(UUID id) {
        return root.resolve(id.toString());
    }
}