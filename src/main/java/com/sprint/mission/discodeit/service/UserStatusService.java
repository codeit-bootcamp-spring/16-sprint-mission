package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.UserStatusDto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface UserStatusService {

    UserStatusDto create(UserStatusCreateRequest request);

    UserStatusDto findById(UUID id);

    List<UserStatusDto> findAll();

    void update(UserStatusUpdateRequest request);

    UserStatusDto updateByUserId(UUID userId, Instant lastActiveAt);

    void delete(UUID id);
}
