package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readStatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readStatus.ReadStatusFindAllRequest;
import com.sprint.mission.discodeit.dto.readStatus.ReadStatusUpdateRequest;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ReadStatusService {
    ReadStatusDto create(ReadStatusCreateRequest createRequest);

    ReadStatusDto findById(UUID id);

    PageResponse<ReadStatusDto> findAllByUserId(ReadStatusFindAllRequest findRequest, Pageable pageable);

    ReadStatusDto update(UUID id, ReadStatusUpdateRequest updateRequest);

    void delete(UUID id);
}
