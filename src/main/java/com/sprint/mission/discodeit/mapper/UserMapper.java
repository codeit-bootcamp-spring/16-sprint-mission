package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.dto.response.user.UserDto;
import com.sprint.mission.discodeit.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    private final BinaryContentMapper binaryContentMapper;

    public UserMapper(BinaryContentMapper binaryContentMapper) {
        this.binaryContentMapper = binaryContentMapper;
    }

    public UserDto toDto(User user, boolean online) {
        BinaryContentDto profile = user.getProfile() == null
                ? null
                : binaryContentMapper.toDto(user.getProfile());

        return new UserDto(
                user.getId(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getUsername(),
                user.getEmail(),
                profile,
                online
        );
    }
}