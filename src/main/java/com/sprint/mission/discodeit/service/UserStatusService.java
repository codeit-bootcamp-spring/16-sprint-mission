package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.UserStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface UserStatusService {
    UserStatus create(UserStatusDto.Request request);

    UserStatus find(UUID statusId);

    List<UserStatus> findAll();

    UserStatus update(UUID statusId, UserDto.UpdateReq request);

    UserStatusDto.Response updateByUserId(UUID userId, Instant request);

    void delete(UUID statusId);
}
