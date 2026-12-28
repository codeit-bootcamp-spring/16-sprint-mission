package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.validation.NotSpace;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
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
    public static class LoginRequest {
        @NotNull
        @NotSpace
        private String username;
        @NotNull
        @NotSpace
        private String password;
    }

    @AllArgsConstructor
    @Getter
    public static class CreateRequest {
        @NotNull
        @NotSpace
        @Size(max = 50)
        private String username;
        @NotBlank
        @Email
        @Size(max = 100)
        private String email;
        @NotNull
        @NotSpace
        @Size(max = 60)
        private String password;
    }

    // 보내지 않은(null) 필드는 기존 값을 유지
    @AllArgsConstructor
    @Getter
    public static class UpdateRequest {
        @NotSpace
        @Size(max = 50)
        private String newUsername;
        @NotSpace
        @Email
        @Size(max = 100)
        private String newEmail;
        @NotSpace
        @Size(max = 60)
        private String newPassword;
    }

    @AllArgsConstructor
    @Getter
    public static class UpdateReq {
        @NotNull
        @PastOrPresent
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
