package com.sprint.mission.discodeit.dto.response.channel;

import com.sprint.mission.discodeit.dto.response.user.UserDto;
import com.sprint.mission.discodeit.entity.ChannelType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChannelDto(
        UUID id,
        String name,
        String description,
        ChannelType type,
        Instant createdAt,
        Instant updatedAt,
        Instant lastMessageAt,
        List<UserDto> participants
) {
    public ChannelDto {
        participants = List.copyOf(participants);
    }
}