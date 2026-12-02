package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("local")
class BinaryContentDeletionTest {

    @Autowired
    private BinaryContentService binaryContentService;

    @Autowired
    private BinaryContentRepository binaryContentRepository;

    @Autowired
    private BinaryContentStorage binaryContentStorage;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Value("${discodeit.storage.local.root-path}")
    private String rootPath;

    private UUID binaryContentId;
    private Path filePath;

    // 각 테스트 실행 전에 독립적인 테스트 데이터를 생성한다.
    @BeforeEach
    void setUp() {

        byte[] bytes = "BinaryContent 삭제 테스트"
                .getBytes(StandardCharsets.UTF_8);

        // 1. 테스트용 바이너리 메타 정보를 생성한다.
        BinaryContent binaryContent = new BinaryContent(
                "delete-test.txt",
                "text/plain",
                (long) bytes.length
        );

        // 2. 메타 정보를 데이터베이스에 저장한다.
        BinaryContent savedBinaryContent =
                binaryContentRepository.saveAndFlush(binaryContent);

        binaryContentId = savedBinaryContent.getId();

        // 3. 실제 바이너리 데이터를 로컬 저장소에 저장한다.
        binaryContentStorage.put(binaryContentId, bytes);

        // 4. 실제 파일의 저장 경로를 설정한다.
        filePath = Path.of(rootPath)
                .resolve(binaryContentId.toString());

        // 5. 메타 정보와 실제 파일의 존재 여부를 확인한다.
        assertTrue(
                binaryContentRepository.existsById(binaryContentId)
        );

        assertTrue(Files.exists(filePath));
    }

    // 바이너리 메타 정보 직접 삭제 테스트
    @Test
    void deleteBinaryContentTest() {

        // 1. 서비스를 통해 바이너리 콘텐츠를 삭제한다.
        binaryContentService.delete(binaryContentId);

        // 2. 메타 정보가 삭제되었는지 확인한다.
        assertFalse(
                binaryContentRepository.existsById(binaryContentId)
        );

        // 3. 실제 파일도 삭제되었는지 확인한다.
        assertTrue(Files.notExists(filePath));
    }

    // 트랜잭션 롤백 시 실제 파일 유지 테스트
    @Test
    void rollbackBinaryContentDeletionTest() {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {

            // 1. 바이너리 콘텐츠 삭제를 요청한다.
            binaryContentService.delete(binaryContentId);

            // 2. DELETE SQL을 실행하고 삭제 콜백을 유도한다.
            binaryContentRepository.flush();

            // 3. 트랜잭션 내부에서 메타 정보 삭제를 확인한다.
            assertFalse(
                    binaryContentRepository.existsById(binaryContentId)
            );

            // 4. 아직 커밋되지 않았으므로 실제 파일은 유지된다.
            assertTrue(Files.exists(filePath));

            // 5. 트랜잭션을 강제로 롤백한다.
            status.setRollbackOnly();
        });

        // 6. 롤백 이후 메타 정보가 유지되는지 확인한다.
        assertTrue(
                binaryContentRepository.existsById(binaryContentId)
        );

        // 7. 실제 파일도 유지되는지 확인한다.
        assertTrue(Files.exists(filePath));
    }

    // 각 테스트 종료 후 테스트용 데이터만 정리한다.
    @AfterEach
    void tearDown() {

        if (binaryContentId != null) {

            try {
                if (binaryContentRepository.existsById(binaryContentId)) {
                    binaryContentService.delete(binaryContentId);
                }
            } finally {
                binaryContentStorage.delete(binaryContentId);
            }
        }
    }
}