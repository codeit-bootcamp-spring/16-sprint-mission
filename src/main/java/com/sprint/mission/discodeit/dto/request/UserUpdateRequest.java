package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "사용자 이름은 공백일 수 없습니다.")
        @Size(max = 50, message = "사용자 이름은 50자 이하여야 합니다.")
        String newUsername,

        @Pattern(regexp = "(?s).*\\S.*", message = "이메일은 공백일 수 없습니다.")
        @Email(message = "이메일 형식을 확인해 주세요.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
        String newEmail,

        @Pattern(regexp = "(?s).*\\S.*", message = "비밀번호는 공백일 수 없습니다.")
        @Size(max = 60, message = "비밀번호는 60자 이하여야 합니다.")
        String newPassword
) {
}