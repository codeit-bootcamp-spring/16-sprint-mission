package com.sprint.mission.discodeit.dto.request;

import org.hibernate.validator.constraints.Length;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UserCreateRequest(
        @NotBlank(message = "사용자 이름은 필수 입력 사항입니다.")
        String username,
        @NotBlank(message = "사용자 이메일은 필수 입력 사항입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        String email,
        @NotBlank(message = "사용자 비밀번호는 필수 입력 사항입니다.")
        @Length(min = 7)
        String password
) {}
