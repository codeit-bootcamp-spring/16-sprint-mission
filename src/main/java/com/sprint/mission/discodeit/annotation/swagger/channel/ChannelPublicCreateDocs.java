package com.sprint.mission.discodeit.annotation.swagger.channel;

import com.sprint.mission.discodeit.dto.ChannelDto;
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
@Operation(summary = "Public Channel 생성")
@ApiResponses({
        @ApiResponse(
                responseCode = "201",
                description = "Public Channel이 성공적으로 생성됨",
                content = @Content(
                        schema = @Schema(implementation = ChannelDto.class)
                )
        ),
        @ApiResponse(
                responseCode = "400",
                description = "잘못된 채널 생성 요청",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(
                                value = "{\"message\":\"채널 이름은 필수입니다.\"}"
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
public @interface ChannelPublicCreateDocs {
}
