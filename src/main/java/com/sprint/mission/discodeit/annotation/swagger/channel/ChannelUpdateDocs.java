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
@Operation(summary = "Channel 정보 수정")
@ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Channel 정보가 성공적으로 수정됨",
                content = @Content(
                        schema = @Schema(implementation = ChannelDto.class)
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Channel을 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"채널을 찾을 수 없습니다.\"}"
                        )
                )
        ),
        @ApiResponse(
                responseCode = "400",
                description = "Private Channel은 수정할 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"PRIVATE 채널은 수정할 수 없습니다.\"}"
                        )
                )
        ),
        @ApiResponse(
                responseCode = "409",
                description = "같은 이름의 Public Channel이 이미 존재함",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"중복된 채널 이름입니다.\"}"
                        )
                )
        )
})
public @interface ChannelUpdateDocs {
}
