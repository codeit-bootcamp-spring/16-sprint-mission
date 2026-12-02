package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Mapper(
        componentModel = "spring",
        uses = BinaryContentMapper.class
)
public interface UserMapper {

    @Mapping(
            target = "online",
            expression = "java(isOnline(user))"
    )
    UserDto toDto(User user);

    default boolean isOnline(User user) {
        if (user == null) {
            return false;
        }

        UserStatus status = user.getStatus();

        return status != null
                && status.getLastActiveAt() != null
                && !status.getLastActiveAt().isBefore(
                Instant.now().minus(5, ChronoUnit.MINUTES)
        );
    }
}