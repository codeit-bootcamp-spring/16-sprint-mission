package com.sprint.mission.discodeit.annotation.swagger.readstatus;

import com.sprint.mission.discodeit.dto.ReadStatusDto;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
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
                        array = @ArraySchema(
                                schema = @Schema(implementation = ReadStatusDto.class)
                        )
                )
        )
})
public @interface ReadStatusFindByUserIdDocs {
}
