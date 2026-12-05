package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Component
@ConditionalOnProperty(
        prefix = "discodeit.storage",
        name = "type",
        havingValue = "local"
)
public class LocalBinaryContentStorage implements BinaryContentStorage {

    private final Path root;

    public LocalBinaryContentStorage(
            @Value("${discodeit.storage.local.root-path}") Path root
    ) {
        this.root = root.toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "파일 저장 경로 생성에 실패했습니다.",
                    exception
            );
        }
    }

    private Path resolvePath(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException(
                    "파일 ID가 필요합니다."
            );
        }

        return root.resolve(id.toString());
    }

    @Override
    public UUID put(UUID id, byte[] bytes) {
        if (bytes == null) {
            throw new IllegalArgumentException(
                    "파일 데이터가 없습니다."
            );
        }

        try {
            Files.write(resolvePath(id), bytes);
            return id;
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "파일 저장에 실패했습니다.",
                    exception
            );
        }
    }

    @Override
    public InputStream get(UUID id) {
        try {
            return Files.newInputStream(resolvePath(id));
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "파일을 읽을 수 없습니다.",
                    exception
            );
        }
    }

    @Override
    public void delete(UUID id) {
        try {
            Files.deleteIfExists(resolvePath(id));
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "파일 삭제에 실패했습니다.",
                    exception
            );
        }
    }

    @Override
    public ResponseEntity<Resource> download(
            BinaryContentDto file
    ) {
        String contentType = file.contentType() == null
                ? "application/octet-stream"
                : file.contentType();

        MediaType mediaType;

        try {
            mediaType = MediaType.parseMediaType(contentType);
        } catch (Exception exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        boolean isImage = contentType.startsWith("image/");

        ContentDisposition disposition = (
                isImage
                        ? ContentDisposition.inline()
                        : ContentDisposition.attachment()
        )
                .filename(
                        file.fileName(),
                        StandardCharsets.UTF_8
                )
                .build();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition.toString()
                )
                .contentType(mediaType)
                .contentLength(file.size())
                .body(
                        new InputStreamResource(
                                get(file.id())
                        )
                );
    }
}