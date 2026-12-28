package com.sprint.mission.discodeit.fixture;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import lombok.Builder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

public class BinaryContentFixture {
    public static BinaryContent defaultBinaryContent() {
        return builder().build();
    }

    public static MockMultipartFile defaultMultipartFile() {
        return new MockMultipartFile(
                "file", "profile.png", "image/png", "mockImageData".getBytes(StandardCharsets.UTF_8));
    }

    public static BinaryContentDto defaultDto() {
        return new BinaryContentDto(UUID.randomUUID(), "profile.png", 3554L, "image/png");
    }

    @Builder
    private static BinaryContent create(UUID id, String fileName, Long size, String contentType) {
        BinaryContent binaryContent = new BinaryContent(fileName, size, contentType);
        if (id != null) {
            ReflectionTestUtils.setField(binaryContent, "id", id);
        }
        return binaryContent;
    }

    public static class BinaryContentBuilder {
        private String fileName = "profile.png";
        private Long size = 3554L;
        private String contentType = "image/png";
    }
}
