package com.sprint.mission.discodeit.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageDto(
        UUID id,
        Instant createdAt,
        Instant updatedAt,
        String content,
        UUID channelId,
        UserDto author,
        List<BinaryContentDto> attachments
) {
    public MessageDto {
        attachments = List.copyOf(attachments);
    }

    @JsonProperty("authorId")
    public UUID authorId() {
        return author == null ? null : author.id();
    }

    @JsonProperty("attachmentIds")
    public List<UUID> attachmentIds() {
        return attachments.stream().map(BinaryContentDto::id).toList();
    }
}
