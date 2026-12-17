package com.sprint.mission.discodeit.annotation.swagger.channel;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(summary = "Private Channel 생성")
@ApiResponses({
        @ApiResponse(
                responseCode = "201",
                description = "Private Channel이 성공적으로 생성됨",
                content = @Content(
                        schema = @Schema(implementation = ChannelDto.class)
                )
        ),
        @ApiResponse(
                responseCode = "400",
                description = "잘못된 참여자 목록",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"참여자 ID가 필요합니다.\"}"
                        )
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "참여자를 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"유저를 찾을 수 없습니다.\"}"
                        )
                )
        )
})
public @interface ChannelPrivateCreateDocs {
}
