package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record MessageCreateRequest(
        // 첨부파일만 보내는 메시지를 위해 빈 문자열은 허용한다.
        @NotNull(message = "메시지 내용은 null일 수 없습니다.")
        @Size(max = 2000, message = "메시지 내용은 2000자 이하여야 합니다.")
        String content,
        @NotNull(message = "채널 ID는 필수입니다.")
        UUID channelId,
        @NotNull(message = "작성자 ID는 필수입니다.")
        UUID authorId
) {

}