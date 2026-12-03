package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ReadStatusMapper {
    @Mapping(source = "channel.id", target = "channelId")
    @Mapping(source = "user.id", target = "userId")
    ReadStatusDto.Response toDto(ReadStatus readStatus);

    List<ReadStatusDto.Response> toDtoList(List<ReadStatus> readStatuses);
}
