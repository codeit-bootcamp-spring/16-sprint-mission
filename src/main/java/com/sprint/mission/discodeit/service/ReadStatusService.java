package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.ReadStatus;

import java.util.List;
import java.util.UUID;

public interface ReadStatusService {
    // 읽음 상태 생성
    ReadStatusDto create(ReadStatusCreateRequest request);

    // ID로 읽음 상태 단건 조회
    ReadStatus find(UUID id);

    // 특정 유저의 모든 읽음 상태 조회
    List<ReadStatusDto> findAllByUserId(UUID userId);

    // 읽음 상태 수정
    ReadStatusDto update(UUID readStatusId, ReadStatusUpdateRequest request);

    // ID로 읽음 상태 삭제
    void delete(UUID id);
}
