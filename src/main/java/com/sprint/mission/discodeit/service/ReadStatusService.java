package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusFindAllRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface ReadStatusService {
    ReadStatusDto create(ReadStatusCreateRequest createRequest);

    ReadStatusDto findById(UUID id);

    PageResponse<ReadStatusDto> findAllByUserId(ReadStatusFindAllRequest findRequest, Pageable pageable);

    ReadStatusDto update(UUID id, ReadStatusUpdateRequest updateRequest);

    void delete(UUID id);
}
