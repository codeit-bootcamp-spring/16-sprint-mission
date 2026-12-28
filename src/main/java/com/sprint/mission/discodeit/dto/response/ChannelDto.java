package com.sprint.mission.discodeit.dto.response;

public record ChannelDto(java.util.UUID id, com.sprint.mission.discodeit.entity.ChannelType type, String name, String description, java.util.List<UserDto> participants, java.time.Instant lastMessageAt) {}
