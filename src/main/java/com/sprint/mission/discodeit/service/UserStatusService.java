package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.dto.userStatus.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.userStatus.UserStatusUpdateRequest;

import java.util.List;
import java.util.UUID;

public interface UserStatusService {
    UserStatusDto create(UserStatusCreateRequest createRequest);

    UserStatusDto findById(UUID id);

    UserStatusDto findByUserId(UUID userId);

    List<UserStatusDto> findAll();

    UserStatusDto update(UUID id, UserStatusUpdateRequest updateRequest);

    UserStatusDto updateByUserId(UUID userId, UserStatusUpdateRequest updateRequest);

    void delete(UUID id);
}
