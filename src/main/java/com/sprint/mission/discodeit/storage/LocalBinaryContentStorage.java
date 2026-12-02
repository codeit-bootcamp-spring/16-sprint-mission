package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.NoSuchElementException;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        name = "discodeit.storage.type",
        havingValue = "local"
)
public class LocalBinaryContentStorage implements BinaryContentStorage {
    @Value("${discodeit.storage.local.root-path}")
    private Path root;

    private Path resolvePath(UUID id) {
        return root.resolve(id.toString());
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException(e.getMessage(), e);
        }
    }

    @Override
    public UUID put(UUID id, byte[] bytes) {
        Path path = this.resolvePath(id);
        if (Files.exists(path)) throw new IllegalStateException("이미 존재하는 파일입니다.");

        try {
            Files.write(path, bytes);
        } catch (IOException e) {
            throw new UncheckedIOException(e.getMessage(), e);
        }
        return id;
    }

    @Override
    public InputStream get(UUID id) {
        Path path = this.resolvePath(id);
        if (Files.notExists(path)) throw new NoSuchElementException("존재하지 않는 파일입니다.");

        try {
            return Files.newInputStream(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e.getMessage(), e);
        }
    }

    @Override
    public ResponseEntity<Resource> download(BinaryContentDto dto) {
        InputStreamResource resource = new InputStreamResource(this.get(dto.id()));
        MediaType mediaType = MediaType.parseMediaType(dto.contentType());
        String disposition = ContentDisposition.attachment()
                .filename(dto.fileName(), StandardCharsets.UTF_8)
                .build()
                .toString();

        return ResponseEntity
                .status(HttpStatus.OK)
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .contentLength(dto.size())
                .body(resource);
    }
}
