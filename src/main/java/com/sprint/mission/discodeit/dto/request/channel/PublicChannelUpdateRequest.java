package com.sprint.mission.discodeit.dto.request.channel;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PublicChannelUpdateRequest(

        // 이름을 생략하면 기존 값을 유지하고, 입력한 경우에는 공백만 있는 이름을 거절한다.
        @Pattern(regexp = "(?s).*[^\\p{javaWhitespace}].*", message = "채널 이름은 필수입니다.")
        @Size(max = 100, message = "채널 이름은 100자 이하여야 합니다.")
        String newName,

        @Size(max = 500, message = "채널 설명은 500자 이하여야 합니다.")
        String newDescription
) {
}
