package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import java.io.InputStream;
import java.util.UUID;

public interface BinaryContentStorage {
    UUID put(UUID id, byte[] bytes);
    InputStream get(UUID id);
    ResponseEntity<? extends Resource> download(BinaryContentDto binaryContent);
}
