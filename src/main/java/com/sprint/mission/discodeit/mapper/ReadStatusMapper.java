package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.stereotype.Component;

// MapStruct를 통해 ReadStatus 엔티티의 DTO 변환 구현체를 자동으로 생성한다.
@Mapper(componentModel = "spring")
public interface ReadStatusMapper {

    // User 엔티티의 ID를 ReadStatusDto의 userId 속성에 매핑한다.
    // Channel 엔티티의 ID를 ReadStatusDto의 channelId 속성에 매핑한다.
    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "channel.id", target = "channelId")
    ReadStatusDto toDto(ReadStatus readStatus);
}
