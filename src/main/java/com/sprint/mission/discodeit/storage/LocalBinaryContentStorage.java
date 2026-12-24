package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.exception.binarycontent.StorageSynchronizationRequiredException;
import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.binarycontent.FileDeleteFailedException;
import com.sprint.mission.discodeit.exception.binarycontent.FileReadFailedException;
import com.sprint.mission.discodeit.exception.binarycontent.FileSaveFailedException;
import com.sprint.mission.discodeit.exception.binarycontent.StorageInitFailedException;
import com.sprint.mission.discodeit.exception.binarycontent.StoredFileNotFoundException;

import jakarta.annotation.PostConstruct;

import lombok.extern.slf4j.Slf4j; // 파일 정리 성공 및 실패 로그

import org.springframework.transaction.support.TransactionSynchronization; // 트랜잭션 완료 콜백 정의
import org.springframework.transaction.support.TransactionSynchronizationManager; // 트랜잭션 상태 확인 및 콜백 등록
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream; // 파일 생성 여부와 데이터 쓰기 과정 구분
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

// 실제 바이너리 데이터를 로컬 디스크에 저장하고 관리하는 구현체
// 데이터베이스의 메타 정보와 실제 바이너리 데이터를 분리하여 관리한다.
@Slf4j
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
            // 저장 디렉터리가 존재하지 않으면 생성한다.
            // 이미 존재하는 디렉터리는 그대로 사용한다.
            Files.createDirectories(root);

        } catch (IOException ioException) {
            // 저장 디렉터리 생성 실패 시 파일 처리 예외를 발생시킨다.
            throw new StorageInitFailedException(ioException);
        }
    }

    // BinaryContent의 ID를 저장 키로 사용하여 실제 파일을 저장한다.
    // 저장 실패 또는 트랜잭션 롤백 시 생성된 파일을 정리한다.
    @Override
    public UUID put(UUID binaryContentId, byte[] bytes) {

        // 1. UUID를 기준으로 실제 파일 저장 경로를 생성한다.
        Path path = resolvePath(binaryContentId);

        // 2. 현재 트랜잭션 활성화 여부를 확인한다.
        boolean transactionActive =
                TransactionSynchronizationManager.isActualTransactionActive();

        // 3. 트랜잭션이 활성화되어 있다면 동기화 가능 여부를 확인한다.
        // 동기화가 비활성화되어 있으면 롤백 콜백을 등록할 수 없으므로
        // 실제 파일을 생성하기 전에 예외를 발생시킨다.
        if (transactionActive
                && !TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new StorageSynchronizationRequiredException();
        }

        // 4. 이번 요청에서 실제 파일을 생성했는지 관리한다.
        // 기존에 존재하는 정상 파일이 잘못 삭제되는 것을 방지한다.
        boolean fileCreated = false;

        try {
            // 5. 새로운 파일을 생성하고 실제 바이너리 데이터를 저장한다.
            // CREATE_NEW 옵션을 사용하여 동일한 UUID의 파일이
            // 이미 존재하면 덮어쓰지 않는다.
            // try-with-resources를 통해 OutputStream을 자동으로 종료한다.
            try (OutputStream outputStream = Files.newOutputStream(
                    path,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            )) {
                // 새로운 파일을 성공적으로 열었음을 기록한다.
                fileCreated = true;

                // 전달받은 실제 바이너리 데이터를 파일에 기록한다.
                outputStream.write(bytes);
            }

            // 6. 활성화된 트랜잭션이 존재하면 롤백 정리 작업을 등록한다.
            // 이후 DB 트랜잭션이 롤백될 경우 생성된 파일도 정리한다.
            if (transactionActive) {
                registerRollbackCleanup(binaryContentId);
            }

            // 파일 쓰기 완료 시점 (DB 롤백 시에는 기존 정리 로그가 추가로 남음)
            log.info("파일 저장 완료: binaryContentId={}, size={}", binaryContentId, bytes.length);

            // 7. 저장에 사용한 BinaryContent의 UUID를 반환한다.
            return binaryContentId;

        } catch (IOException ioException) {

            // 파일 저장 또는 스트림 종료 과정에서 오류가 발생한 경우
            // 이번 요청에서 생성한 파일만 정리한다.
            if (fileCreated) {
                cleanupFailedFile(path, ioException);
            }

            // 최초 파일 저장 실패 원인을 포함한 예외를 발생시킨다.
            throw new FileSaveFailedException(binaryContentId, ioException);

        } catch (RuntimeException exception) {

            // 트랜잭션 동기화 등록 실패 등의 런타임 예외가 발생한 경우에도
            // 이번 요청에서 생성한 파일을 정리한다.
            if (fileCreated) {
                cleanupFailedFile(path, exception);
            }

            // 기존 런타임 예외를 그대로 전달한다.
            throw exception;
        }
    }

    // BinaryContent의 ID를 기준으로 저장된 파일을 조회한다.
    @Override
    public InputStream get(UUID binaryContentId) {

        // 1. UUID에 해당하는 실제 파일 경로를 확인한다.
        Path path = resolvePath(binaryContentId);

        try {
            // 2. 실제 바이너리 데이터를 InputStream으로 반환한다.
            // 파일 전체를 한 번에 메모리에 적재하지 않고
            // 스트림을 통해 데이터를 읽을 수 있도록 한다.
            return Files.newInputStream(path);

        } catch (NoSuchFileException exception) {

            log.warn("저장된 파일 없음: binaryContentId={}", binaryContentId);

            // 해당 UUID의 실제 바이너리 파일이 존재하지 않는 경우
            // 리소스 미존재 예외를 발생시킨다.
            throw new StoredFileNotFoundException(binaryContentId);

        } catch (IOException ioException) {

            // 파일을 여는 과정에서 기타 I/O 오류가 발생한 경우
            // 파일 처리 예외를 발생시킨다.
            throw new FileReadFailedException(binaryContentId, ioException);
        }
    }

    // BinaryContentDto의 메타 정보를 기반으로 다운로드 응답을 생성한다.
    @Override
    public ResponseEntity<Resource> download(
            BinaryContentDto binaryContentDto) {

        // 1. Content-Type이 없으면 일반 바이너리 타입으로 응답한다.
        String contentType = binaryContentDto.contentType();
        MediaType mediaType = (contentType == null || contentType.isBlank())
                ? MediaType.APPLICATION_OCTET_STREAM
                : MediaType.parseMediaType(contentType);

        // 2. 다운로드할 파일의 원본 이름을 설정한다.
        // UTF-8 인코딩을 적용하여 한글 및 다국어 파일명을 지원한다.
        ContentDisposition contentDisposition =
                ContentDisposition.attachment()
                        .filename(
                                binaryContentDto.fileName(),
                                StandardCharsets.UTF_8
                        )
                        .build();

        // 3. UUID를 기준으로 저장된 실제 바이너리 데이터를 조회한다.
        InputStream inputStream = get(binaryContentDto.id());

        // 4. InputStream을 HTTP 응답에 사용할 Resource로 변환한다.
        // Spring MVC에서 스트림 기반 파일 응답을 처리할 수 있도록 한다.
        Resource resource = new InputStreamResource(inputStream);

        // 전송 완료가 아니라 응답 생성 시점
        log.info("파일 다운로드 응답 생성: binaryContentId={}, size={}",
                binaryContentDto.id(), binaryContentDto.size());

        // 5. 파일 다운로드를 위한 HTTP 응답을 구성하여 반환한다.
        // Content-Type: 파일의 MIME 타입
        // Content-Length: 메타데이터에 저장된 파일 크기
        // Content-Disposition: 다운로드 방식 및 원본 파일명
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

        // 1. UUID를 기준으로 삭제할 실제 파일 경로를 확인한다.
        Path path = resolvePath(binaryContentId);

        try {
            // 2. 해당 경로에 파일이 존재하는 경우 삭제한다.
            // 파일이 이미 존재하지 않으면 별도의 예외를 발생시키지 않는다.
            Files.deleteIfExists(path);

        } catch (IOException ioException) {

            // 실제 파일 삭제 과정에서 I/O 오류가 발생한 경우
            // 파일 처리 예외를 발생시킨다.
            throw new FileDeleteFailedException(binaryContentId, ioException);
        }
    }

    // BinaryContent의 UUID를 기준으로 실제 파일 경로를 생성한다.
    private Path resolvePath(UUID binaryContentId) {

        // 원본 파일명이 아닌 UUID를 실제 저장 키로 사용한다.
        return root.resolve(binaryContentId.toString());
    }

    // 트랜잭션 롤백 시 생성된 실제 바이너리 파일을 정리한다.
    private void registerRollbackCleanup(UUID binaryContentId) {

        // 현재 트랜잭션에 완료 시점에 실행할 콜백을 등록한다.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        // 1. 트랜잭션의 최종 완료 상태를 확인한다.
                        // 롤백된 경우에만 이번 트랜잭션에서 생성한 파일을 삭제한다.
                        if (status == STATUS_ROLLED_BACK) {

                            try {
                                // 2. DB 메타데이터 저장이 취소되었으므로
                                // 실제 파일도 삭제하여 고아 파일 발생을 방지한다.
                                delete(binaryContentId);

                                log.info(
                                        "트랜잭션 롤백에 따른 바이너리 파일 정리 완료: {}",
                                        binaryContentId
                                );

                            } catch (RuntimeException exception) {

                                // 파일 정리에 실패하면 원인과 UUID를 로그에 기록한다.
                                log.error(
                                        "트랜잭션 롤백에 따른 바이너리 파일 정리 실패: {}",
                                        binaryContentId,
                                        exception
                                );
                            }

                        } else if (status == STATUS_UNKNOWN) {

                            // 트랜잭션의 실제 커밋 여부를 확정할 수 없으므로
                            // 파일을 임의로 삭제하지 않고 경고 로그를 기록한다.
                            log.warn(
                                    "트랜잭션 완료 상태를 확인할 수 없습니다: {}",
                                    binaryContentId
                            );
                        }

                        // STATUS_COMMITTED 상태에서는
                        // 생성된 파일을 정상적으로 유지한다.
                    }
                }
        );
    }

    // 파일 저장 과정에서 예외가 발생한 경우 생성된 파일을 정리한다.
    private void cleanupFailedFile(Path path, Throwable cause) {

        try {
            // 이번 저장 과정에서 생성된 불완전한 파일을 삭제한다.
            Files.deleteIfExists(path);

            log.info(
                    "저장 실패에 따른 바이너리 파일 정리 완료: {}",
                    path
            );

        } catch (IOException | RuntimeException exception) {

            // 파일 정리 과정에서 추가 예외가 발생하더라도
            // 최초 저장 실패 원인이 가려지지 않도록 예외 정보를 보존한다.
            cause.addSuppressed(exception);

            log.error(
                    "저장 실패에 따른 바이너리 파일 정리 실패: {}",
                    path,
                    exception
            );
        }
    }
}
