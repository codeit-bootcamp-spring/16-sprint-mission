package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentStorageException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class LocalBinaryContentStorageTest {

    @TempDir
    Path root;

    private final UUID id = UUID.randomUUID();

    @Test
    void 쓰기에_실패하면_원인을_담아_예외를_던진다() {
        // 없는 폴더를 루트로 지정해 쓰기 실패를 만듦
        LocalBinaryContentStorage storage = new LocalBinaryContentStorage(root.resolve("missing"));

        assertThatThrownBy(() -> storage.put(id, new byte[]{1}))
                .isInstanceOfSatisfying(BinaryContentStorageException.class, this::assertDetailsAndCause);
    }

    @Test
    void 읽기에_실패하면_원인을_담아_예외를_던진다() throws IOException {
        LocalBinaryContentStorage storage = new LocalBinaryContentStorage(root);
        storage.put(id, new byte[]{1});
        Path file = root.resolve(id.toString());
        // 권한을 막아도 읽히는 환경(root 계정, Windows)에서는 건너뜀
        assumeTrue(file.toFile().setReadable(false) && !Files.isReadable(file));

        assertThatThrownBy(() -> storage.get(id))
                .isInstanceOfSatisfying(BinaryContentStorageException.class, this::assertDetailsAndCause);
    }

    private void assertDetailsAndCause(BinaryContentStorageException e) {
        assertThat(e.getDetails()).isEqualTo(Map.of("contentId", id));
        assertThat(e).hasCauseInstanceOf(IOException.class);
    }
}
