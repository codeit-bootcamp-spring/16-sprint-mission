package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.Message;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface MessageMapper {

  @Mapping(target = "id", source = "message.id")
  @Mapping(target = "channelId", source = "message.channel.id")
  @Mapping(target = "author", source = "authorDto")
  @Mapping(target = "attachments", source = "attachments")
  MessageDto toDto(
          Message message,
          UserDto authorDto,
          List<BinaryContentDto> attachments
  );
}