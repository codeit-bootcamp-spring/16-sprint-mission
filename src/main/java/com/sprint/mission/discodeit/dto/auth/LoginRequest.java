package com.sprint.mission.discodeit.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginRequest {

    @NotBlank(message = "사용자 이름은 필수입니다.")
    @Schema(description = "사용자 이름", example = "user1234")
    private String username;

    @NotBlank(message = "비밀번호는 필수입니다.")
    @Schema(
            description = "사용자 비밀번호",
            example = "1234",
            format = "password"
    )
    private String password;
}
