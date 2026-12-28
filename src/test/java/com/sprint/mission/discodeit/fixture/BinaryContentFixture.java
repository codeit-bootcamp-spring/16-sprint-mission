package com.sprint.mission.discodeit.fixture;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.mock.web.MockMultipartFile;

public class BinaryContentFixture {
    public static MockMultipartFile createMultipartFile() {
        return new MockMultipartFile(
                "file",
                "profile.png",
                "image/png",
                "mockImageData".getBytes(StandardCharsets.UTF_8)
        );
    }

    public static BinaryContent createBinaryContent() {
        UUID fixedId = UUID.randomUUID();

        return new BinaryContent("profile.png", 3554L, "image/png") {
            @Override
            public UUID getId() {
                return fixedId;
            }
        };
    }

    public static BinaryContentDto createBinaryContentDto() {
        return new BinaryContentDto(
                UUID.randomUUID(),
                "profile.png",
                3554L,
                "image/png"
        );
    }
}
