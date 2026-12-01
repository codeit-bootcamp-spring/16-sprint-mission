package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserMapper {

    private final BinaryContentMapper binaryContentMapper;

    public UserDto toDto(User user) {
        BinaryContent content = user.getProfile();
        BinaryContentDto profile = content == null ? null : binaryContentMapper.toDto(content);
        UserStatus status = user.getStatus();
        return new UserDto(user.getId(), user.getUsername(), user.getEmail(), profile,
                status != null && status.isOnline(), user.getCreatedAt(), user.getUpdatedAt());
    }

    public UserDto toDto(UserRepository.UserSummary user) {
        BinaryContentDto profile = user.getProfileId() == null ? null
                : binaryContentMapper.toDto(user.getProfileId(), user.getFileName(), user.getSize(), user.getContentType());
        return new UserDto(user.getId(), user.getUsername(), user.getEmail(), profile,
                UserStatus.isOnline(user.getLastActiveAt()), user.getCreatedAt(), user.getUpdatedAt());
    }
}
