package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Mapper(componentModel = "spring",uses = UserMapper.class)
public interface  ChannelMapper {

    @Mapping(target = "lastMessageAt",source="lastMessageAt")
    @Mapping(target = "participants",source = "participants")
    ChannelDto toDto(Channel channel, Instant lastMessageAt, List<UserDto> participants);

    default ChannelDto toDtoEntities(
            Channel channel,
            List<Message> messages,
            List<ReadStatus> readStatuses,
            UserMapper userMapper
    ){
        if (channel==null){
            return null;
        }
        Instant lastMessageAt = messages.stream()
                .map(Message::getCreatedAt)
                .max(Comparator.naturalOrder())
                .orElse(Instant.MIN);

        List<UserDto> participants = channel.getType().equals(ChannelType.PRIVATE)
                ? readStatuses.stream()
                .map(ReadStatus::getUser)
                .map(userMapper::toDto)
                .toList()
                : List.of();
        return toDto(channel, lastMessageAt, participants);
    }
}
