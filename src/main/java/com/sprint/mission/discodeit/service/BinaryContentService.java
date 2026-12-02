package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.request.binary.BinaryContentCreateRequest;

import java.util.List;
import java.util.UUID;

public interface BinaryContentService {

    // 바이너리 콘텐츠 생성
    BinaryContentDto create(BinaryContentCreateRequest request);

    // ID로 단건 조회
    BinaryContentDto find(UUID id);

    // ID 목록으로 조회
    List<BinaryContentDto> findAllByIdIn(List<UUID> ids);

    // ID로 삭제
    void delete(UUID id);
}
