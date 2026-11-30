package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;
import org.mapstruct.Mapper;

import java.time.Instant;

@Mapper(
        componentModel = "spring",
        uses = {UserMapper.class}
)
public interface ChannelMapper {
    ChannelDto toDto(Channel channel, Instant lastMessageAt);
}
