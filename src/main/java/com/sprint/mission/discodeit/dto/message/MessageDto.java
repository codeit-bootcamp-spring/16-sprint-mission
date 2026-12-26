package com.sprint.mission.discodeit.dto.message;

import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.dto.user.UserDto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record MessageDto(

        @Schema(description = "메시지 ID")
        UUID id,

        @Schema(description = "메시지 생성 시각")
        Instant createdAt,

        @Schema(description = "메시지 수정 시각")
        Instant updatedAt,

        @Schema(description = "메시지 내용", example = "안녕하세요!")
        String content,

        @Schema(description = "채널 ID")
        UUID channelId,

        @Schema(description = "메시지 작성자 정보")
        UserDto author,

        @Schema(description = "첨부 파일 목록")
        List<BinaryContentDto> attachments
) {
}
