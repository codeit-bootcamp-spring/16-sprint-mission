package com.sprint.mission.discodeit.storage;

import com.sprint.mission.discodeit.dto.BinaryContentDto;

import org.springframework.http.ResponseEntity;

import java.io.InputStream;
import java.util.UUID;

// 바이너리 데이터의 저장 및 로드를 담당하는 인터페이스
// 저장 매체의 확장성을 고려하여 로컬 및 원격 저장소의 공통 기능을 정의한다.
public interface BinaryContentStorage {

    // BinaryContent의 ID(UUID)를 저장 키로 사용하여
    // 실제 바이너리 데이터(byte[])를 저장하고 UUID를 반환한다.
    UUID put(UUID binaryContentId, byte[] bytes);

    // BinaryContent의 ID(UUID)를 기준으로
    // 저장된 바이너리 데이터를 읽어 InputStream으로 반환한다.
    InputStream get(UUID binaryContentId);

    // BinaryContentDto의 메타 정보를 바탕으로
    // HTTP API를 통해 파일을 다운로드할 수 있는 응답을 반환한다.
    ResponseEntity<?> download(BinaryContentDto binaryContentDto);

    // BinaryContent의 ID(UUID)를 기준으로
    // 저장된 실제 바이너리 데이터를 삭제한다.
    void delete(UUID binaryContentId);
}
