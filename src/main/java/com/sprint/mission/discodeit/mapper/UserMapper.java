package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class UserMapper {
    private final BinaryContentMapper binaryContentMapper;

    public UserDto toDto(User user) {
        BinaryContentDto profile = user.getProfile() == null
                ? null : binaryContentMapper.toDto(user.getProfile());

        return new UserDto(
                user.getId(),
                Instant.now(),
                user.getUpdatedAt(),
                user.getUsername(),
                user.getEmail(),
                profile,
                user.getUserStatus() == null ? null : user.getUserStatus().isOnline()
        );
    }
}
