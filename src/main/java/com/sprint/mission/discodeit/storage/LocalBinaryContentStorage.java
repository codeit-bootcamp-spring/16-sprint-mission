package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exceptions.FileProcessingException;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;

import jakarta.annotation.PostConstruct;

import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

// 실제 바이너리 데이터를 로컬 디스크에 저장하고 관리하는 구현체
public class LocalBinaryContentStorage implements BinaryContentStorage {

    // 바이너리 데이터가 저장될 최상위 디렉터리
    private final Path root;

    // 외부에서 전달받은 저장 경로를 초기화한다.
    public LocalBinaryContentStorage(Path root) {
        this.root = root;
    }

    // Spring Bean 초기화 시 파일 저장 디렉터리를 생성한다.
    @PostConstruct
    public void init() {

        try {
            Files.createDirectories(root);

        } catch (IOException ioException) {
            throw new FileProcessingException(
                    "파일 저장 디렉터리를 생성할 수 없습니다.",
                    ioException
            );
        }
    }

    // BinaryContent의 ID를 저장 키로 사용하여 실제 파일을 저장한다.
    @Override
    public UUID put(UUID binaryContentId, byte[] bytes) {

        // 1. UUID를 기준으로 파일 저장 경로를 생성한다.
        Path path = resolvePath(binaryContentId);

        try {
            // 2. 실제 바이너리 데이터를 로컬 디스크에 저장한다.
            // 동일한 UUID의 파일이 이미 존재하면 덮어쓰지 않는다.
            Files.write(path, bytes, StandardOpenOption.CREATE_NEW);

            // 3. 저장에 사용한 UUID를 반환한다.
            return binaryContentId;

        } catch (IOException ioException) {
            throw new FileProcessingException(
                    "바이너리 데이터를 저장할 수 없습니다.",
                    ioException
            );
        }
    }

    // BinaryContent의 ID를 기준으로 저장된 파일을 조회한다.
    @Override
    public InputStream get(UUID binaryContentId) {

        // 1. UUID에 해당하는 파일 경로를 확인한다.
        Path path = resolvePath(binaryContentId);

        try {
            // 2. 저장된 파일을 InputStream으로 반환한다.
            return Files.newInputStream(path);

        } catch (NoSuchFileException exception) {
            throw new ResourceNotFoundException(
                    "저장된 바이너리 파일을 찾을 수 없습니다."
            );

        } catch (IOException ioException) {
            throw new FileProcessingException(
                    "바이너리 데이터를 읽을 수 없습니다.",
                    ioException
            );
        }
    }

    // BinaryContentDto의 메타 정보를 기반으로 다운로드 응답을 생성한다.
    @Override
    public ResponseEntity<Resource> download(
            BinaryContentDto binaryContentDto) {

        // 1. 다운로드할 파일의 MIME 타입을 설정한다.
        MediaType mediaType =
                MediaType.parseMediaType(binaryContentDto.contentType());

        // 2. 다운로드할 원본 파일명을 설정한다.
        ContentDisposition contentDisposition =
                ContentDisposition.attachment()
                        .filename(
                                binaryContentDto.fileName(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        // 3. 저장된 바이너리 데이터를 조회한다.
        InputStream inputStream = get(binaryContentDto.id());

        // 4. InputStream을 HTTP 응답에 사용할 Resource로 변환한다.
        Resource resource = new InputStreamResource(inputStream);

        // 5. 파일 다운로드를 위한 HTTP 응답을 구성하여 반환한다.
        return ResponseEntity.ok()
                .contentType(mediaType)
                .contentLength(binaryContentDto.size())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        contentDisposition.toString()
                )
                .body(resource);
    }

    // BinaryContent의 ID를 기준으로 저장된 실제 파일을 삭제한다.
    @Override
    public void delete(UUID binaryContentId) {

        // 1. UUID를 기준으로 삭제할 파일의 경로를 확인한다.
        Path path = resolvePath(binaryContentId);

        try {
            // 2. 해당 경로에 파일이 존재하는 경우 삭제한다.
            Files.deleteIfExists(path);

        } catch (IOException ioException) {
            throw new FileProcessingException(
                    "바이너리 데이터를 삭제할 수 없습니다.",
                    ioException
            );
        }
    }

    // BinaryContent의 UUID를 기준으로 실제 파일 경로를 생성한다.
    private Path resolvePath(UUID binaryContentId) {

        return root.resolve(binaryContentId.toString());
    }
}
