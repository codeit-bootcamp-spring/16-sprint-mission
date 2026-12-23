package com.sprint.mission.discodeit.dto.request.users;

import jakarta.validation.constraints.Email; // 이메일 형식 검사
import jakarta.validation.constraints.Pattern; // 지정한 정규표현식에 맞는지 검사
import jakarta.validation.constraints.Size;

// Swagger API 문서에서 데이터의 구조와 형식(타입, 설명 등)을 정의하는 어노테이션
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "UserUpdateRequest",
        description = "수정할 User 정보"
)
public record UserUpdateRequest(

        // 부분 수정에서 생략한 값(null)은 허용하고 전달된 값만 검사한다.
        @Pattern(
                regexp = UserValidation.NON_WHITESPACE,
                message = "사용자 이름에는 공백을 포함할 수 없습니다.")
        @Size(max = 50, message = "사용자 이름은 50자 이하여야 합니다.")
        String newUsername,

        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Pattern(
                regexp = UserValidation.NON_WHITESPACE,
                message = "이메일에는 공백을 포함할 수 없습니다.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
        String newEmail,

        @Pattern(
                regexp = UserValidation.NON_WHITESPACE,
                message = "비밀번호는 공백을 포함할 수 없습니다.")
        String newPassword
) {
}
