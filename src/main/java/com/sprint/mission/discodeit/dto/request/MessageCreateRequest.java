package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record MessageCreateRequest(
    @Size(max = 2000, message = "메시지는 2000자 이하여야 합니다.") String content,
    @NotNull(message = "채널 ID는 필수입니다.")
    UUID channelId,
    @NotNull(message = "작성자 ID는 필수입니다.")
    UUID authorId
) {

}
