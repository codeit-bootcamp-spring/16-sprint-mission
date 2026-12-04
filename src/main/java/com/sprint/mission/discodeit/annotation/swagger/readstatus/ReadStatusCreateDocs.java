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
@Operation(summary = "Message 읽음 상태 생성")
@ApiResponses({
        @ApiResponse(
                responseCode = "201",
                description = "Message 읽음 상태가 성공적으로 생성됨",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ReadStatusDto.class
                        )
                )
        ),
        @ApiResponse(
                responseCode = "400",
                description = "잘못된 읽음 상태 생성 요청",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = {
                                @ExampleObject(
                                        name = "사용자 ID 누락",
                                        value = "{\"message\":\"사용자 ID는 필수입니다.\"}"
                                ),
                                @ExampleObject(
                                        name = "채널 ID 누락",
                                        value = "{\"message\":\"채널 ID는 필수입니다.\"}"
                                )
                        }
                )

        ),
        @ApiResponse(
                responseCode = "403",
                description = "비공개 채널의 읽음 상태를 임의로 생성할 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = @ExampleObject(
                                value = "{\"message\":\"비공개 채널의 읽음 상태를 생성할 수 없습니다.\"}"
                        )
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Channel 또는 User를 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = {
                                @ExampleObject(
                                        name = "사용자 없음",
                                        value = "{\"message\":\"사용자를 찾을 수 없습니다.\"}"
                                ),
                                @ExampleObject(
                                        name = "채널 없음",
                                        value = "{\"message\":\"채널을 찾을 수 없습니다.\"}"
                                )
                        }
                )
        ),
        @ApiResponse(
                responseCode = "409",
                description = "이미 읽음 상태가 존재함",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = @ExampleObject(
                                value = "{\"message\":\"이미 존재하는 읽음 상태입니다.\"}"
                        )
                )
        )
})
public @interface ReadStatusCreateDocs {
}
