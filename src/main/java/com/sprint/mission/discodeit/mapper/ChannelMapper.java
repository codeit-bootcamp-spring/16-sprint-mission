package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.List;

@Mapper(componentModel = "spring")
public abstract class ChannelMapper {
    @Autowired
    protected UserMapper userMapper;

    @Mapping(target = "participants", expression = "java(mapParticipants(channel, readStatuses))")
    @Mapping(target = "lastMessageAt", expression = "java(mapLastMessageAt(channel, lastMessages))")
    public abstract ChannelDto toDto(Channel channel, List<ReadStatus> readStatuses, List<Message> lastMessages);

    protected List<UserDto> mapParticipants(Channel channel, List<ReadStatus> readStatuses) {
        return readStatuses.stream()
                .filter(readStatus -> readStatus.getChannel().getId().equals(channel.getId()))
                .map(readStatus -> userMapper.toDto(readStatus.getUser()))
                .toList();
    }

    protected Instant mapLastMessageAt(Channel channel, List<Message> lastMessages) {
        return lastMessages.stream()
                .filter(message -> message.getChannel().getId().equals(channel.getId()))
                .map(BaseEntity::getCreatedAt)
                .findFirst()
                .orElse(null);
    }
}
