package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.Message;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = {BinaryContentMapper.class, UserMapper.class})
public interface MessageMapper {
    @Mapping(source = "channel.id", target = "channelId")
    MessageDto.Response toDto(Message message);

    List<MessageDto.Response> toDtoList(List<Message> messages);
}
