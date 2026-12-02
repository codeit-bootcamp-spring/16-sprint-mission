package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.User;

import java.util.List;
import java.util.UUID;

public interface UserService {
    User create(User request, BinaryContentDto.Request profile);
    User find(UUID userId);
    List<User> findAll();
    User update(UUID id, BinaryContentDto.Request profile, UserDto.Request request);
    void delete(UUID userId);
}
