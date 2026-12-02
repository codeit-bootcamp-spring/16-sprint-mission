package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        prefix = "discodeit.storage",
        name = "type",
        havingValue = "local"
)
public class LocalBinaryContentStorage implements BinaryContentStorage {

    @Value("${discodeit.storage.local.root-path}")
    private String rootPath;

    private Path rootDirectory;

    @PostConstruct
    public void init() {
        try {
            rootDirectory = Paths.get(rootPath);
            Files.createDirectories(rootDirectory);
        } catch (IOException e) {
            throw new IllegalStateException("파일 저장 폴더를 생성할 수 없습니다.", e);
        }
    }

    private Path resolvePath(UUID binaryContentId) {
        return rootDirectory.resolve(binaryContentId.toString());
    }

    @Override
    public UUID put(UUID binaryContentId, byte[] bytes) {
        try {
            Files.write(resolvePath(binaryContentId), bytes);
            return binaryContentId;
        } catch (IOException e) {
            throw new IllegalStateException("파일을 저장할 수 없습니다.", e);
        }
    }

    @Override
    public InputStream get(UUID binaryContentId) {
        try {
            return Files.newInputStream(resolvePath(binaryContentId));
        } catch (IOException e) {
            throw new IllegalStateException("파일을 읽을 수 없습니다.", e);
        }
    }

    @Override
    public ResponseEntity<?> download(BinaryContentDto binaryContent) {
        InputStream inputStream = get(binaryContent.id());
        Resource resource = new InputStreamResource(inputStream);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(binaryContent.contentType()))
                .contentLength(binaryContent.size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(binaryContent.fileName())
                                .build()
                                .toString()
                )
                .body(resource);
    }
    @Override
    public void delete(UUID binaryContentId) {
        try {
            Files.deleteIfExists(resolvePath(binaryContentId));
        } catch (IOException e) {
            throw new IllegalStateException("파일을 삭제할 수 없습니다.", e);
        }
    }
}