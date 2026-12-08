package com.sprint.mission.discodeit.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@NoArgsConstructor
@Getter
@Setter
public class UserDto {

    @AllArgsConstructor
    @Getter
    public static class Request {
        private String username;
        private String email;
        private String password;
    }

    @AllArgsConstructor
    @Getter
    public static class UpdateReq {
        private Instant newLastActiveAt;
    }

    @AllArgsConstructor
    @Getter
    public static class Response {
        private UUID id;
        private String username;
        private String email;
        private BinaryContentDto.Response profile;
        private Boolean online;
    }
}
