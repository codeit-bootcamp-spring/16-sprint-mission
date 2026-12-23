package com.sprint.mission.discodeit.dto.request.users;

import jakarta.validation.constraints.Email; // 이메일 형식 검사
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Swagger API 문서에서 데이터의 구조와 형식(타입, 설명 등)을 정의하는 어노테이션
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "UserCreateRequest",
        description = "User 생성 정보"
)
public record UserCreateRequest(
        // @Pattern은 null을 허용하므로 생성 시 필수인 세 필드에 @NotNull을 함께 적용한다.
        @NotNull(message = "사용자 이름은 필수입니다.")
        @Pattern(regexp = UserValidation.NON_WHITESPACE, message = "사용자 이름에는 공백을 포함할 수 없습니다.")
        @Size(max = 50, message = "사용자 이름은 50자 이하여야 합니다.")
        String username,

        @NotNull(message = "이메일은 필수입니다.")
        @Pattern(regexp = UserValidation.NON_WHITESPACE, message = "이메일에는 공백을 포함할 수 없습니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
        String email,

        @NotNull(message = "비밀번호는 필수입니다.")
        @Pattern(regexp = UserValidation.NON_WHITESPACE, message = "비밀번호는 공백을 포함할 수 없습니다.")
        String password
) {
}
