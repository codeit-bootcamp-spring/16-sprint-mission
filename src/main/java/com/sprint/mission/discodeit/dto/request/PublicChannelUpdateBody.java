package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.Pattern;

public record PublicChannelUpdateBody(
        @Pattern(regexp = "(?s).*\\S.*", message = "채널 이름은 공백일 수 없습니다.") String newName,
        String newDescription
) {
}
