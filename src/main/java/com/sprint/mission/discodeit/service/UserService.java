package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface UserService {
    User create(User request);
    User find(UUID userId);
    List<User> findAll();
    User update(UUID id, BinaryContent profile, UserDto.Request request);
    void delete(UUID userId);
}
