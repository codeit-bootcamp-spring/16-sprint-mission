package com.sprint.mission.discodeit.dto.channel;

import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.entity.ChannelType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

public record ChannelDto(
        UUID id,

        @Schema(example = "PUBLIC", allowableValues = {"PUBLIC", "PRIVATE"})
        ChannelType type,

        @Schema(example = "위클리 페이퍼")
        String name,

        @Schema(example = "매주 위클리 페이퍼 토픽을 제공하는 채널입니다.")
        String description,

        UserDto participants,

        Instant lastMessageAt
) {
}
