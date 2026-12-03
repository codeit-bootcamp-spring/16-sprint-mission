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
        description = """
                커서 페이지네이션을 활용하여 특정 Channel의 Message 목록을 조회합니다.
                
                - 최초 조회 시 커서 정보를 전달하지 않습니다.
                - 다음 조회 시 이전 응답의 nextCursor 정보를 전달합니다.
                - cursorCreatedAt과 cursorId는 함께 전달해야 합니다.
                - 기본 조회 크기는 50개이며, 1~100개까지 조회할 수 있습니다.
                - 생성 시각과 메시지 ID를 기준으로 내림차순 정렬합니다.
                - 다음 페이지가 존재하지 않으면 nextCursor는 null을 반환합니다.
                """,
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
        ),
        @ApiResponse(
                responseCode = "400",
                description = "잘못된 커서 정보 또는 메시지 조회 크기",
                content = @Content(
                        mediaType = "application/json"
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "Channel을 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json"
                )
        )
})
public @interface MessageReadDocs {
}
