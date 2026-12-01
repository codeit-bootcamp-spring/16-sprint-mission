package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.UserStatus;
import org.springframework.stereotype.Component;

@Component
public class UserStatusMapper {

    public UserStatusDto toDto(UserStatus status) {
        return new UserStatusDto(status.getId(), status.getCreatedAt(), status.getUpdatedAt(),
                status.getUserId(), status.getLastActiveAt(), status.isOnline());
    }
}
