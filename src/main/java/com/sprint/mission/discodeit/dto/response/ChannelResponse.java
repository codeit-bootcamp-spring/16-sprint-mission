package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.ChannelType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChannelResponse(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        ChannelType type,
        String name,
        String description,
        List<UserDto> participants,
        Instant lastMessageAt
) {
    public ChannelResponse(ChannelDto channel) {
        this(channel.id(), channel.createdAt(), channel.updatedAt(),
                channel.type(), channel.name(), channel.description(), channel.participants(), channel.lastMessageAt());
    }
}
