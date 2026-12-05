package com.sprint.mission.discodeit.annotation.swagger.auth;

import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(summary = "로그인")
@ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "로그인 성공",
                content = @Content(
                        schema = @Schema(implementation = UserDto.class)
                )
        ),
        @ApiResponse(
                responseCode = "400",
                description = "잘못된 로그인 요청",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"아이디 또는 비밀번호가 일치하지 않습니다.\"}"
                        )
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "일치하는 사용자 정보를 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"아이디 또는 비밀번호가 일치하지 않습니다.\"}"
                        )
                )
        )
})
public @interface AuthLoginDocs {
}
