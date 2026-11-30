package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.user.UserDto;
import com.sprint.mission.discodeit.entity.User;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserDto toDto(User user, boolean online) {
        UUID profileId = user.getProfile() == null
                ? null
                : user.getProfile().getId();

        return new UserDto(
                user.getId(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getUsername(),
                user.getEmail(),
                profileId,
                online
        );
    }
}