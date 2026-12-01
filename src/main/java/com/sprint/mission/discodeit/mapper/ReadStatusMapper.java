package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.springframework.stereotype.Component;

@Component
public class ReadStatusMapper {

    public ReadStatusDto toDto(ReadStatus status) {
        return new ReadStatusDto(status.getId(), status.getCreatedAt(), status.getUpdatedAt(),
                status.getUserId(), status.getChannelId(), status.getLastReadAt());
    }
}
