package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ReadStatusResponse;

import java.util.List;
import java.util.UUID;

public interface ReadStatusService {

    ReadStatusResponse create(ReadStatusCreateRequest request);

    List<ReadStatusResponse> findAllByUserId(UUID userId);

    ReadStatusResponse update(ReadStatusUpdateRequest request);

    void delete(UUID id);
}
