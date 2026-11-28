package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.entity.Message;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** 메시지 정보를 서비스 외부에 전달하는 DTO입니다. */
public record MessageDto(
        UUID id,
        String content,
        UUID authorId,
        UUID channelId,
        List<UUID> attachmentIds,
        Instant createdAt,
        Instant updatedAt
) {
    public MessageDto {
        attachmentIds = List.copyOf(attachmentIds);
    }

    public static MessageDto from(Message message) {
        return new MessageDto(
                message.getId(),
                message.getContent(),
                message.getAuthorId(),
                message.getChannelId(),
                message.getAttachmentIds(),
                message.getCreatedAt(),
                message.getUpdatedAt()
        );
    }
}
