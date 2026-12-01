package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.entity.ChannelType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ChannelDto(
        UUID id,
        ChannelType type,
        String name,
        String description,
        Instant createdAt,
        Instant updatedAt,
        Instant lastMessageAt,
        List<UserDto> participants
) {
    public ChannelDto {
        participants = List.copyOf(participants);
    }

    public List<UUID> participantUserIds() {
        return participants.stream().map(UserDto::id).toList();
    }
}
