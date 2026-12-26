package com.sprint.mission.discodeit.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UserUpdateRequest(
        UUID userId,
        @Pattern(regexp = "(?s).*\\S.*", message = "사용자 이름은 공백일 수 없습니다.")
        @Size(max = 50, message = "사용자 이름은 50자 이하여야 합니다.") String username,
        @Email(message = "이메일 형식이 올바르지 않습니다.") @Pattern(regexp = "(?s).*\\S.*", message = "이메일은 공백일 수 없습니다.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.") String email,
        @Pattern(regexp = "(?s).*\\S.*", message = "비밀번호는 공백일 수 없습니다.") String password,
        BinaryContentCreateRequest profileImage
) {}
