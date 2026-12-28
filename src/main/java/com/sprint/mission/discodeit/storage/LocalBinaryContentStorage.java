package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.storage.StorageFileAlreadyExistsException;
import com.sprint.mission.discodeit.exception.storage.StorageFileNotFoundException;
import com.sprint.mission.discodeit.exception.storage.StorageIoException;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Slf4j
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
            log.info("[Storage] 로컬 스토리지 디렉토리 초기화 완료 - rootPath={}", root.toAbsolutePath());
        } catch (IOException e) {
            throw StorageIoException.of("init", e);
        }
    }

    @Override
    public UUID put(UUID id, byte[] bytes) {
        Path path = resolvePath(id);
        log.debug("[Storage] 파일 쓰기 시작 - id={}, path={}, size={}bytes", id, path, bytes.length);

        if (Files.exists(path)) {
            throw StorageFileAlreadyExistsException.withId(id);
        }

        try {
            Files.write(path, bytes);
            log.debug("[Storage] 파일 쓰기 완료 - id={}, path={}", id, path);
        } catch (IOException e) {
            throw StorageIoException.of("put", id, e);
        }
        return id;
    }

    @Override
    public InputStream get(UUID id) {
        Path path = resolvePath(id);
        log.debug("[Storage] 파일 스트림 조회 시작 - id={}, path={}", id, path);

        if (Files.notExists(path)) {
            throw StorageFileNotFoundException.withId(id);
        }

        try {
            return Files.newInputStream(path);
        } catch (IOException e) {
            throw StorageIoException.of("get", id, e);
        }
    }

    @Override
    public ResponseEntity<Resource> download(BinaryContentDto dto) {
        log.debug("[Storage] 파일 다운로드 응답 생성 - id={}, fileName={}, contentType={}, size={}bytes",
                dto.id(), dto.fileName(), dto.contentType(), dto.size());

        InputStreamResource resource = new InputStreamResource(get(dto.id()));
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