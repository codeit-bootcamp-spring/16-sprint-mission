package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class UserMapper {
    private final BinaryContentMapper binaryContentMapper;

    public UserDto toDto(User user) {
        if (user == null) return null;
        UserStatus status = user.getStatus();
        boolean online = status != null && status.getLastActiveAt() != null &&
                !status.getLastActiveAt().isBefore(Instant.now().minus(5, ChronoUnit.MINUTES));
        return new UserDto(user.getId(), user.getUsername(), user.getEmail(),
                binaryContentMapper.toDto(user.getProfile()), online);
    }
}
