package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record MessageCreateRequest(
    // 첨부파일만 보내면 content가 ""로 오기 때문에 @NotBlank 대신 @NotNull을 사용한다
    @NotNull(message = "메시지 내용은 필수입니다.")
    String content,

    @NotNull(message = "채널 ID는 필수입니다.")
    UUID channelId,

    @NotNull(message = "작성자 ID는 필수입니다.")
    UUID authorId
) {

}
