package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.request.binary.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("local")
class BinaryContentCreationTest {

    @Autowired
    private BinaryContentService binaryContentService;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // 기존 파일 저장소와 분리된 테스트 전용 저장 경로
    private static final Path TEST_ROOT = Path.of(
            System.getProperty("java.io.tmpdir"),
            "discodeit-creation-test-" + UUID.randomUUID()
    );

    private UUID binaryContentId;

    // 테스트 실행 시에만 바이너리 파일 저장 경로를 변경한다.
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {

        registry.add(
                "discodeit.storage.local.root-path",
                TEST_ROOT::toString
        );
    }

    // 바이너리 파일 생성 및 트랜잭션 커밋 테스트
    @Test
    void commitBinaryContentCreationTest() throws IOException {

        // 1. 테스트용 바이너리 데이터를 생성한다.
        byte[] bytes = "BinaryContent 생성 COMMIT 테스트"
                .getBytes(StandardCharsets.UTF_8);

        BinaryContentCreateRequest request =
                new BinaryContentCreateRequest(
                        "creation-commit-test.txt",
                        "text/plain",
                        (long) bytes.length,
                        bytes
                );

        // 2. 서비스를 통해 바이너리 콘텐츠를 생성한다.
        BinaryContentDto response =
                binaryContentService.create(request);

        binaryContentId = response.id();

        Path filePath = TEST_ROOT.resolve(
                binaryContentId.toString()
        );

        // 3. 커밋 이후 DB 메타 정보가 유지되는지 확인한다.
        assertTrue(
                binaryContentRepository.existsById(binaryContentId)
        );

        // 4. 커밋 이후 실제 파일이 유지되는지 확인한다.
        assertTrue(Files.isRegularFile(filePath));

        // 5. 원본 데이터와 저장된 파일의 내용이 일치하는지 확인한다.
        assertArrayEquals(bytes, Files.readAllBytes(filePath));
    }

    // 바이너리 파일 생성 이후 트랜잭션 롤백 테스트
    @Test
    void rollbackBinaryContentCreationTest() {

        // 1. 테스트용 바이너리 데이터를 생성한다.
        byte[] bytes = "BinaryContent 생성 ROLLBACK 테스트"
                .getBytes(StandardCharsets.UTF_8);

        BinaryContentCreateRequest request =
                new BinaryContentCreateRequest(
                        "creation-rollback-test.txt",
                        "text/plain",
                        (long) bytes.length,
                        bytes
                );

        // 2. 트랜잭션을 직접 제어하기 위한 객체를 생성한다.
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {

            // 3. 트랜잭션 내부에서 바이너리 콘텐츠를 생성한다.
            BinaryContentDto response =
                    binaryContentService.create(request);

            binaryContentId = response.id();

            Path filePath = TEST_ROOT.resolve(
                    binaryContentId.toString()
            );

            // 4. INSERT SQL이 실제 실행되도록 한다.
            binaryContentRepository.flush();

            // 5. 롤백 이전에 DB 메타 정보가 존재하는지 확인한다.
            assertTrue(
                    binaryContentRepository.existsById(binaryContentId)
            );

            // 6. 롤백 이전에 실제 파일이 존재하는지 확인한다.
            assertTrue(Files.isRegularFile(filePath));

            // 7. 트랜잭션을 강제로 롤백한다.
            status.setRollbackOnly();
        });

        Path filePath = TEST_ROOT.resolve(
                binaryContentId.toString()
        );

        // 8. 롤백 이후 DB 메타 정보가 제거되었는지 확인한다.
        assertFalse(
                binaryContentRepository.existsById(binaryContentId)
        );

        // 9. 롤백 이후 실제 파일도 제거되었는지 확인한다.
        assertTrue(Files.notExists(filePath));
    }

    // 각 테스트 종료 후 해당 테스트에서 생성한 데이터만 정리한다.
    @AfterEach
    void tearDown() throws IOException {

        if (binaryContentId != null) {

            // 1. 남아 있는 테스트용 메타 정보를 삭제한다.
            if (binaryContentRepository.existsById(binaryContentId)) {

                binaryContentService.delete(binaryContentId);
            }

            // 2. 남아 있는 테스트용 실제 파일을 정리한다.
            Files.deleteIfExists(
                    TEST_ROOT.resolve(binaryContentId.toString())
            );
        }
    }

    // 모든 테스트 종료 후 테스트 전용 저장 디렉터리를 정리한다.
    @AfterAll
    static void cleanUpDirectory() throws IOException {

        Files.deleteIfExists(TEST_ROOT);
    }
}