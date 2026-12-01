package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.ChannelType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChannelListResponse(
        UUID id,
        ChannelType type,
        String name,
        String description,
        List<UUID> participantIds,
        List<UserDto> participants,
        Instant lastMessageAt
) {
    public ChannelListResponse(ChannelDto channel) {
        this(channel.id(), channel.type(), channel.name(), channel.description(),
                channel.participantUserIds(), channel.participants(), channel.lastMessageAt());
    }
}
