package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.Message;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(
        componentModel = "spring",
        uses = {UserMapper.class, BinaryContentMapper.class},
        injectionStrategy = InjectionStrategy.CONSTRUCTOR
)
public interface MessageMapper {
    @Mapping(target = "channelId", source = "channel.id")
    MessageDto toDto(Message message);
}
