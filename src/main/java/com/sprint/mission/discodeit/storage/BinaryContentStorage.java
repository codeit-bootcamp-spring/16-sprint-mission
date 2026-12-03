package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import org.springframework.http.ResponseEntity;

import java.io.InputStream;
import java.util.UUID;

public interface BinaryContentStorage {

    public UUID put(UUID binaryContentId, byte[] bytes);
    public InputStream  get(UUID binaryContentId);
    public ResponseEntity<?> download(BinaryContentDto dto);
    public void delete(UUID id);
}
