package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;

import org.springframework.stereotype.Component;

@Component
public class ReadStatusMapper {

    // ReadStatus 엔티티를 ReadStatusDto로 변환한다.
    public ReadStatusDto toDto(ReadStatus readStatus) {

        return new ReadStatusDto(
                readStatus.getId(),
                readStatus.getUser().getId(),
                readStatus.getChannel().getId(),
                readStatus.getLastReadAt()
        );
    }
}
