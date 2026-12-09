package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

// MapStruct는 중첩된 프로퍼티에 접근할 때, null 검사도 자동으로 생성합니다.
@Mapper(componentModel = "spring")
public interface ReadStatusMapper {

    // source: Entity에서 가져올 속성
    // target: DTO에 매핑할 속성
    @Mapping(source = "user.id", target = "userId")
    @Mapping(source = "channel.id", target = "channelId")
    ReadStatusDto toDto(ReadStatus readStatus);
}

