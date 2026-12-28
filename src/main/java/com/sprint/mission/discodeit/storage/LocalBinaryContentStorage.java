package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentAlreadyExistsException;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentStorageException;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "discodeit.storage.type", havingValue = "local")
@Slf4j
public class LocalBinaryContentStorage implements BinaryContentStorage {
    private final Path root;

    public LocalBinaryContentStorage(@Value("${discodeit.storage.local.root-path}") Path root) {
        this.root = root;
    }

    @PostConstruct
    void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public UUID put(UUID binaryContentId, byte[] bytes) {
        log.debug("파일 저장 시작: contentId={}", binaryContentId);
        Path path = resolvePath(binaryContentId);
        if (Files.exists(path)) {
            throw new BinaryContentAlreadyExistsException(Map.of("contentId", binaryContentId));
        }
        try {
            Files.write(path, bytes);
        } catch (IOException e) {
            throw new BinaryContentStorageException(Map.of("contentId", binaryContentId), e);
        }
        log.info("파일 저장 완료: contentId={}", binaryContentId);
        return binaryContentId;
    }

    @Override
    public InputStream get(UUID binaryContentId) {
        log.debug("파일 조회 시작: contentId={}", binaryContentId);
        Path path = resolvePath(binaryContentId);
        if (Files.notExists(path)) {
            throw new BinaryContentNotFoundException(Map.of("contentId", binaryContentId));
        }
        try {
            InputStream inputStream = Files.newInputStream(path);
            log.debug("파일 스트림 열기 완료: contentId={}", binaryContentId);
            return inputStream;
        } catch (IOException e) {
            throw new BinaryContentStorageException(Map.of("contentId", binaryContentId), e);
        }
    }

    @Override
    public ResponseEntity<Resource> download(BinaryContentDto.Response binaryContent) {
        log.debug("파일 다운로드 시작: contentId={}", binaryContent.getId());
        InputStreamResource resource = new InputStreamResource(get(binaryContent.getId()));

        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .contentType(toMediaType(binaryContent.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(binaryContent.getFileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString());
        if (binaryContent.getSize() != null) {
            response.contentLength(binaryContent.getSize());
        }
        log.info("파일 다운로드 응답 준비 완료: contentId={}", binaryContent.getId());
        return response.body(resource);
    }

    private MediaType toMediaType(String contentType) {
        try {
            return contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
        } catch (InvalidMediaTypeException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private Path resolvePath(UUID binaryContentId) {
        return root.resolve(binaryContentId.toString());
    }
}
