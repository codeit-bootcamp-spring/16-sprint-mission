package com.sprint.mission.discodeit.annotation.swagger.readstatus;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(summary = "User의 Message 읽음 상태 목록 조회")
@ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Message 읽음 상태 목록 조회 성공",
                content = @Content(
                        mediaType = "application/json",
                        array = @ArraySchema(
                                schema = @Schema(
                                        implementation = ReadStatusDto.class
                                )
                        )
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "User를 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = @ExampleObject(
                                value = "{\"message\":\"사용자를 찾을 수 없습니다.\"}"
                        )
                )
        )
})
public @interface ReadStatusFindByUserIdDocs {
}
