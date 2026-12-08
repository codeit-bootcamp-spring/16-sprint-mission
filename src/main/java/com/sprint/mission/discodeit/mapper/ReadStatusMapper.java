package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.springframework.stereotype.Component;

@Component
public class ReadStatusMapper {
    public ReadStatusDto toDto(ReadStatus readStatus) {
        return new ReadStatusDto(readStatus.getId(), readStatus.getUserId(),
                                 readStatus.getChannelId(), readStatus.getLastReadAt());
    }
}
