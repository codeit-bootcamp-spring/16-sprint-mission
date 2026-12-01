package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.response.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.springframework.stereotype.Component;

@Component
public class ReadStatusMapper {
    public ReadStatusDto toDto(ReadStatus status) {
        return new ReadStatusDto(status.getId(), status.getUser().getId(),
                status.getChannel().getId(), status.getLastReadAt());
    }
}
