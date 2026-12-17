package com.sprint.mission.discodeit.annotation.swagger.readstatus;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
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
@Operation(summary = "Message 읽음 상태 수정")
@ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Message 읽음 상태가 성공적으로 수정됨",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ReadStatusDto.class
                        )
                )
        ),
        @ApiResponse(
                responseCode = "400",
                description = "잘못된 읽음 상태 수정 요청",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = @ExampleObject(
                                value = "{\"message\":\"마지막 읽은 시각은 필수입니다.\"}"
                        )
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Message 읽음 상태를 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = @ExampleObject(
                                value = "{\"message\":\"읽음 상태를 찾을 수 없습니다.\"}"
                        )
                )
        )
})
public @interface ReadStatusUpdateDocs {
}
