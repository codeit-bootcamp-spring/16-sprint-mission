package com.sprint.mission.discodeit.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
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
        @NotNull
        private UUID userId;
        @NotNull
        private UUID channelId;
        @NotNull
        @PastOrPresent
        private Instant lastReadAt;
    }

    @AllArgsConstructor
    @Getter
    public static class UpdateReq{
        @NotNull
        @PastOrPresent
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
