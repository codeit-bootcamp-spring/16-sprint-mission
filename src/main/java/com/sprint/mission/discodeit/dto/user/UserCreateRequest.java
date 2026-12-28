
package com.sprint.mission.discodeit.dto.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record UserCreateRequest(

        @Schema(example = "user1234")
        @NotBlank(message = "사용자 이름은 필수입니다.")
        @Size(max = 50, message = "사용자 이름은 50자 이하여야 합니다.")
        String username,

        @Schema(example = "user1234@example.com")
        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "올바른 이메일 형식이 아닙니다.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
        String email,

        @Schema(example = "1234")
        @NotBlank(message = "비밀번호는 필수입니다.")
        @Size(max = 60, message = "비밀번호는 60자 이하여야 합니다.")
        String password
) {
}
