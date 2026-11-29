package com.sprint.mission.discodeit.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;

public record UpdatePart(
        @Pattern(regexp = "(?s).*\\S.*", message = "사용자 이름은 공백일 수 없습니다.") String newUsername,
        @Email(message = "이메일 형식이 올바르지 않습니다.") @Pattern(regexp = "(?s).*\\S.*", message = "이메일은 공백일 수 없습니다.") String newEmail,
        @Pattern(regexp = "(?s).*\\S.*", message = "비밀번호는 공백일 수 없습니다.") String newPassword
) {
}
