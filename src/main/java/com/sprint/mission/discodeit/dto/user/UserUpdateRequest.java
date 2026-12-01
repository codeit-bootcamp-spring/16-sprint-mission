package com.sprint.mission.discodeit.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import lombok.Builder;

@Builder
public record UserUpdateRequest(

        @Schema(example = "newUser1234")
        String newUsername,

        @Schema(example = "newUser1234@example.com")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        String newEmail,

        @Schema(example = "5678")
        String newPassword
) {
}
