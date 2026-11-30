package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.user.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface UserService {
    UserDto create(UserCreateRequest createRequest, MultipartFile profileImage);

    UserDto update(UUID userId, UserUpdateRequest updateRequest, MultipartFile profileImage);

    UserDto findById(UUID id);

    List<UserDto> findAll();

    void delete(UUID id);
}
