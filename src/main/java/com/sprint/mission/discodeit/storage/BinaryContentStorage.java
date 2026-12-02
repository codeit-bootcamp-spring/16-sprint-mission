package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import org.springframework.http.ResponseEntity;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

public interface BinaryContentStorage {

    // BinaryContent ID를 키로 바이트를 저장하고 사용한 ID를 반환합니다.
    UUID put(UUID id, byte[] bytes);

    // 반환된 스트림은 호출한 쪽에서 닫습니다.
    InputStream get(UUID id);

    // 파일 메타데이터를 바탕으로 다운로드 응답을 반환합니다.
    ResponseEntity<?> download(BinaryContentDto binaryContentDto);

    void deleteAfterCommit(List<UUID> ids);
}
