package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserMapper {
    private final BinaryContentMapper binaryContentMapper;
    public UserDto toDto(User user) {
        BinaryContent profile = user.getProfile();
        BinaryContentDto profileDto = profile == null ? null : binaryContentMapper.toDto(profile);
        UserStatus status = user.getStatus();
        boolean online = status != null && status.isOnline();
        return new UserDto(user.getId(), user.getUsername(),user.getEmail(), profileDto, online);
    }
}