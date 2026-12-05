package com.sprint.mission.discodeit.dto.response;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
public record MessageDto(java.util.UUID id, java.time.Instant createdAt, java.time.Instant updatedAt, String content, java.util.UUID channelId, UserDto author, java.util.List<BinaryContentDto> attachments) {}
