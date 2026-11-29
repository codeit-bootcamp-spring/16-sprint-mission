package com.sprint.mission.discodeit.annotation.swagger.readstatus;

import com.sprint.mission.discodeit.dto.ReadStatusDto;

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
                        schema = @Schema(implementation = ReadStatusDto.class)
                )
        ),
        @ApiResponse(
                responseCode = "400",
                description = "이미 읽음 상태가 존재함",
                content = @Content(
                        mediaType = "*/*",
                        examples = @ExampleObject(
                                value = "ReadStatus with userId {userId} and channelId {channelId} already exists"
                        )
                )

        ),
        @ApiResponse(
                responseCode = "404",
                description = "User 또는 Channel을 찾을 수 없음",
                content = @Content(
                        mediaType = "*/*",
                        examples = @ExampleObject(
                                value = "Channel | User with id {channelId | userId} not found"
                        )
                )
        )
})
public @interface ReadStatusCreateDocs {
}
