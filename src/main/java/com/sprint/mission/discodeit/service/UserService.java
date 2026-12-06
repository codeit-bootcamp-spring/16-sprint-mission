package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.user.*;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface UserService {
    UserDto create(UserCreateRequest createRequest, MultipartFile profileImage);

    UserDto update(UUID userId, UserUpdateRequest updateRequest, MultipartFile profileImage);

    UserDto findById(UUID id);

    PageResponse<UserDto> findAll(Instant cursor, Pageable pageable);

    void delete(UUID id);
}
