package com.sprint.mission.discodeit.annotation.swagger.message;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(
        summary = "Channel의 Message 목록 조회",
        operationId = "findAllByChannelId"

)
@ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Message 목록 조회 성공",
                useReturnTypeSchema = true,
                content = @Content(
                        mediaType = "*/*"
                )
        )
})
public @interface MessageReadDocs {
}
