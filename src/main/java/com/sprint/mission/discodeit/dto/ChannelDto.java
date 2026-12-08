package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.entity.ChannelType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@Getter
public class ChannelDto {

    @AllArgsConstructor
    @Getter
    public static class Request {
        private String name;
        private String description;
        private List<UUID> participantIds; // 비공개 채널 생성 시에만 사용
    }

    @AllArgsConstructor
    @Getter
    public static class Response {
        private UUID id;
        private ChannelType type;
        private String name;
        private String description;
        private List<UserDto.Response> participants;
        private Instant lastMessageAt;
    }
}
