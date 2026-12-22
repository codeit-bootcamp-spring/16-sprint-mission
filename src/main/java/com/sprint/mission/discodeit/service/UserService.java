package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

public interface UserService {

    UserDto createUser(
            UserCreateRequest dto,
            MultipartFile profile
    ) throws IOException;

    UserDto findUser(UUID userId);

    List<UserDto> findAllUsers();

    UserDto updateUser(
            UUID userId,
            UserUpdateRequest dto,
            MultipartFile profile
    ) throws IOException;

    void deleteUser(UUID userId);
}
