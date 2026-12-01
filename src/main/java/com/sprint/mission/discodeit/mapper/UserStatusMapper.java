package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.entity.UserStatus;

import org.springframework.stereotype.Component;

@Component
public class UserStatusMapper {

    // UserStatus 엔티티를 UserStatusDto로 변환한다.
    public UserStatusDto toDto(UserStatus userStatus) {

        return new UserStatusDto(
                userStatus.getId(),
                userStatus.getUser().getId(),
                userStatus.getLastActiveAt()
        );
    }
}
