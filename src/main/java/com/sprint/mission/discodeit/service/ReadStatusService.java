package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;

import java.util.List;
import java.util.UUID;

public interface ReadStatusService {
    ReadStatusDto.Response create(ReadStatusDto.Request request);
    ReadStatus find(UUID statusId);
    List<ReadStatusDto.Response> findAllByUserId(UUID userId);
    ReadStatusDto.Response update(UUID readStatusId, ReadStatusDto.UpdateReq request);
    void delete(UUID statusId);
}
