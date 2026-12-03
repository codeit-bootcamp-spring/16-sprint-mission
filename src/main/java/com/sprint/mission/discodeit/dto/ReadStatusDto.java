package com.sprint.mission.discodeit.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor
@Getter
public class ReadStatusDto {

    @AllArgsConstructor
    @Getter
    public static class Request {
        private UUID userId;
        private UUID channelId;
        private Instant lastReadAt;
    }

    @AllArgsConstructor
    @Getter
    public static class UpdateReq{
        private Instant newLastReadAt;
    }

    @AllArgsConstructor
    @Getter
    public static class Response {
        private UUID id;
        private UUID userId;
        private UUID channelId;
        private Instant lastReadAt;
    }
}
