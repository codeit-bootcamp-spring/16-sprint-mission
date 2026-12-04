package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.exceptions.FileProcessingException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.mockito.MockedStatic;

import static org.mockito.Mockito.mockStatic;

import java.io.FilterOutputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.nio.file.StandardOpenOption;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LocalBinaryContentStorageTest {

    // 테스트 전용 임시 파일 저장 디렉터리
    @TempDir
    Path tempDir;

    private LocalBinaryContentStorage binaryContentStorage;

    // 각 테스트 실행 전에 독립적인 저장소를 초기화한다.
    @BeforeEach
    void setUp() {

        binaryContentStorage =
                new LocalBinaryContentStorage(tempDir);

        binaryContentStorage.init();
    }

    // 동일 UUID로 파일 저장 시 기존 파일 보호 테스트
    @Test
    void preventDuplicateBinaryContentFileTest() throws IOException {

        // 1. 테스트용 바이너리 콘텐츠 UUID를 생성한다.
        UUID binaryContentId = UUID.randomUUID();

        // 2. 최초 저장할 바이너리 데이터를 생성한다.
        byte[] originalBytes = "BinaryContent 최초 저장 테스트"
                .getBytes(StandardCharsets.UTF_8);

        // 3. 동일한 UUID에 다시 저장할 바이너리 데이터를 생성한다.
        byte[] duplicateBytes = "BinaryContent 중복 저장 테스트"
                .getBytes(StandardCharsets.UTF_8);

        // 4. 최초 바이너리 파일을 저장한다.
        UUID savedId = binaryContentStorage.put(
                binaryContentId,
                originalBytes
        );

        Path filePath = tempDir.resolve(
                binaryContentId.toString()
        );

        // 5. 최초 파일이 정상적으로 저장되었는지 확인한다.
        assertEquals(binaryContentId, savedId);

        assertTrue(Files.isRegularFile(filePath));

        assertArrayEquals(
                originalBytes,
                Files.readAllBytes(filePath)
        );

        // 6. 동일한 UUID로 파일을 다시 저장하면 예외가 발생한다.
        FileProcessingException exception = assertThrows(
                FileProcessingException.class,
                () -> binaryContentStorage.put(
                        binaryContentId,
                        duplicateBytes
                )
        );

        // 7. 발생한 예외 메시지가 올바른지 확인한다.
        assertEquals(
                "바이너리 데이터를 저장할 수 없습니다.",
                exception.getMessage()
        );

        // 8. 예외의 실제 원인이 파일 중복인지 확인한다.
        assertInstanceOf(
                FileAlreadyExistsException.class,
                exception.getCause()
        );

        // 9. 중복 저장 실패 이후에도 기존 파일이 유지되는지 확인한다.
        assertTrue(Files.isRegularFile(filePath));

        // 10. 기존 파일의 크기가 변경되지 않았는지 확인한다.
        assertEquals(
                (long) originalBytes.length,
                Files.size(filePath)
        );

        // 11. 기존 바이너리 데이터가 변경되지 않았는지 확인한다.
        assertArrayEquals(
                originalBytes,
                Files.readAllBytes(filePath)
        );
    }

    // 파일 생성 이후 IOException 발생 시 실제 파일 정리 테스트
    @Test
    void cleanupFileAfterIOExceptionTest() {

        // 1. 테스트용 바이너리 콘텐츠 UUID를 생성한다.
        UUID binaryContentId = UUID.randomUUID();

        // 2. 테스트용 바이너리 데이터를 생성한다.
        byte[] bytes = "BinaryContent IOException 테스트"
                .getBytes(StandardCharsets.UTF_8);

        // 3. 실제 파일이 저장될 경로를 설정한다.
        Path filePath = tempDir.resolve(
                binaryContentId.toString()
        );

        // 4. 파일 쓰기 과정에서 발생시킬 IOException을 생성한다.
        IOException writeException =
                new IOException("테스트용 파일 쓰기 실패");

        try (MockedStatic<Files> mockedFiles =
                     mockStatic(Files.class)) {

            // 5. 실제 파일 생성 이후 쓰기 과정에서 예외를 발생시킨다.
            mockedFiles.when(() -> Files.newOutputStream(
                    filePath,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            )).thenAnswer(invocation -> {

                // 실제 파일 시스템을 통해 파일을 생성한다.
                OutputStream realOutputStream =
                        filePath.getFileSystem()
                                .provider()
                                .newOutputStream(
                                        filePath,
                                        StandardOpenOption.CREATE_NEW,
                                        StandardOpenOption.WRITE
                                );

                return new FilterOutputStream(realOutputStream) {

                    @Override
                    public void write(byte[] data) throws IOException {

                        // 일부 바이너리 데이터를 실제 파일에 저장한다.
                        out.write(data, 0, 1);

                        // 예외 발생 이전에 실제 파일이 생성되었는지 확인한다.
                        assertTrue(filePath.toFile().isFile());

                        // 파일 쓰기 실패 상황을 강제로 발생시킨다.
                        throw writeException;
                    }
                };
            });

            // 6. 파일 정리 요청은 실제 파일 시스템에서 수행한다.
            mockedFiles.when(() -> Files.deleteIfExists(filePath))
                    .thenAnswer(invocation ->
                            filePath.getFileSystem()
                                    .provider()
                                    .deleteIfExists(filePath)
                    );

            // 7. 파일 저장 실패 시 FileProcessingException을 검증한다.
            FileProcessingException exception = assertThrows(
                    FileProcessingException.class,
                    () -> binaryContentStorage.put(
                            binaryContentId,
                            bytes
                    )
            );

            // 8. 예외 메시지가 올바른지 확인한다.
            assertEquals(
                    "바이너리 데이터를 저장할 수 없습니다.",
                    exception.getMessage()
            );

            // 9. 최초 발생한 IOException이 유지되는지 확인한다.
            assertSame(
                    writeException,
                    exception.getCause()
            );

            // 10. 실제 파일 삭제 메서드가 호출되었는지 확인한다.
            mockedFiles.verify(
                    () -> Files.deleteIfExists(filePath)
            );
        }

        // 11. 저장 실패 이후 불완전한 파일이 제거되었는지 확인한다.
        assertTrue(Files.notExists(filePath));
    }

    // 파일 생성 이후 RuntimeException 발생 시 실제 파일 정리 테스트
    @Test
    void cleanupFileAfterRuntimeExceptionTest() {

        // 1. 테스트용 바이너리 콘텐츠 UUID를 생성한다.
        UUID binaryContentId = UUID.randomUUID();

        // 2. 실제 파일이 저장될 경로를 설정한다.
        Path filePath = tempDir.resolve(
                binaryContentId.toString()
        );

        // 3. 파일 저장 이전에 해당 파일이 존재하지 않는지 확인한다.
        assertTrue(Files.notExists(filePath));

        // 4. null 데이터를 전달하여 RuntimeException을 발생시킨다.
        assertThrows(
                NullPointerException.class,
                () -> binaryContentStorage.put(
                        binaryContentId,
                        null
                )
        );

        // 5. 저장 실패 이후 생성된 실제 파일이 제거되었는지 확인한다.
        assertTrue(Files.notExists(filePath));
    }
}
