package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import java.util.List;
import java.util.UUID;

public record MessageCreateRequest(
        String content,
        UUID channelId,
        UUID authorId,
        List<BinaryContentCreateRequest> attachments
) {
    public MessageCreateRequest {
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
        if ((content == null || content.isBlank()) && attachments.isEmpty()) {
            throw new InvalidInputException("메시지 내용 또는 첨부 파일은 필수입니다.");
        }
    }
}
