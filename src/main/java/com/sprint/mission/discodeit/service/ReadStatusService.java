package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;

import java.util.List;
import java.util.UUID;

public interface ReadStatusService {

    ReadStatusDto createReadStatus(ReadStatusCreateRequest dto);

    ReadStatusDto findReadStatus(UUID readStatusId);

    List<ReadStatusDto> findAllReadStatusesByUserId(UUID userId);

    ReadStatusDto updateReadStatus(UUID readStatusId, ReadStatusUpdateRequest dto);

    void deleteReadStatus(UUID readStatusId);
}
