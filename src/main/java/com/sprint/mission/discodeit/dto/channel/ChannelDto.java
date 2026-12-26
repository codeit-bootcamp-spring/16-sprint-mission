package com.sprint.mission.discodeit.dto.channel;

import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.ChannelType;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Builder
public record ChannelDto(

        @Schema(description = "채널 ID")
        UUID id,

        @Schema(description = "채널 유형", example = "PUBLIC")
        ChannelType type,

        @Schema(description = "채널 이름", example = "일반 채널")
        String name,

        @Schema(
                description = "채널 설명",
                example = "자유롭게 대화하는 채널입니다."
        )
        String description,

        @Schema(description = "채널 참여자 목록")
        List<UserDto> participants,

        @Schema(
                description = "마지막 메시지 전송 시각",
                example = "2026-12-01T07:30:00Z"
        )
        Instant lastMessageAt
) {
}