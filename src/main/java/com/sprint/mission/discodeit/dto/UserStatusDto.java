package com.sprint.mission.discodeit.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor
@Getter
public class UserStatusDto {

    @AllArgsConstructor
    @Getter
    public static class Request {
        @NotNull
        private UUID userId;
    }

    @AllArgsConstructor
    @Getter
    public static class Response {
        private UUID id;
        private UUID userId;
        private Instant lastActiveAt;
    }
}
