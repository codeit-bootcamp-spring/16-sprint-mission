package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.Channel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ChannelMapper {
    default ChannelDto toDto(Channel channel, Instant lastMessageAt, List<UUID> participantIds, Map<UUID, UserDto> users) {
        List<UserDto> participants = participantIds.stream().map(users::get).filter(Objects::nonNull).toList();
        return toDto(channel, lastMessageAt, participants);
    }

    @Mapping(target = "lastMessageAt", source = "lastMessageAt")
    ChannelDto toDto(Channel channel, Instant lastMessageAt, List<UserDto> participants);
}
