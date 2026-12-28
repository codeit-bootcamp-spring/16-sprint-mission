package com.sprint.mission.discodeit.dto.request;

import org.hibernate.validator.constraints.Length;

import jakarta.validation.constraints.Email;

public record UserUpdateRequest(
        String newUsername,
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        String newEmail,
        @Length(min = 7, message = "비밀번호는 7자 이상이어야 합니다.")
        String newPassword
) {

}
