package com.sprint.mission.discodeit.dto;

import com.sprint.mission.discodeit.entity.ChannelType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
    public static class PublicCreateRequest {
        @NotBlank(message = "비워 둘 수 없습니다.")
        @Size(max = 100)
        private String name;
        @NotBlank
        @Size(max = 500)
        private String description;
    }

    @AllArgsConstructor
    @Getter
    public static class PrivateCreateRequest {
        @NotEmpty
        private List<@NotNull UUID> participantIds;
    }

    // 보내지 않은(null) 필드는 기존 값을 유지
    @AllArgsConstructor
    @Getter
    public static class UpdateRequest {
        // @NotBlank는 null도 거절하므로, 보냈을 때만 공백이 아닌 문자가 있는지 검사
        @Pattern(regexp = "(?s).*\\S.*", message = "비워 둘 수 없습니다.")
        @Size(max = 100)
        private String newName;
        @Size(min = 1, max = 500)
        private String newDescription;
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
