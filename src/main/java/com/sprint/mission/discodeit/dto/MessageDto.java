package com.sprint.mission.discodeit.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@NoArgsConstructor
@Getter
public class MessageDto {

    @NoArgsConstructor
    @AllArgsConstructor
    @Getter
    public static class Request {
        private String content;
        private UUID channelId;
        private UUID authorId;
    }

    @AllArgsConstructor
    @Getter
    public static class Response {
        private UUID id;
        private Instant createdAt;
        private Instant updatedAt;
        private String content;
        private UUID channelId;
        private UserDto.Response author;
        private List<BinaryContentDto.Response> attachments;
    }
}
