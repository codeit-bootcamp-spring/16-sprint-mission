package com.sprint.mission.discodeit.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record UserUpdateRequest(

        @Schema(example = "newUser1234")
        @Size(max = 50, message = "사용자 이름은 50자 이하여야 합니다.")
        @Pattern(regexp = "(?sU).*\\S.*", message = "사용자 이름은 비어 있을 수 없습니다.")
        String newUsername,

        @Schema(example = "newUser1234@example.com")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
        @Pattern(regexp = "(?sU).*\\S.*", message = "이메일은 비어 있을 수 없습니다.")
        String newEmail,

        @Schema(example = "5678")
        @Size(max = 60, message = "비밀번호는 60자 이하여야 합니다.")
        @Pattern(regexp = "(?sU).*\\S.*", message = "비밀번호는 비어 있을 수 없습니다.")
        String newPassword
) {
}
