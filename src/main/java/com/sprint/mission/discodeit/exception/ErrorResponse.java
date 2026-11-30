package com.sprint.mission.discodeit.exception;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "에러 응답")
public record ErrorResponse(

        @Schema(description = "에러 종류", example = "Bad Request")
        String error,

        @Schema(description = "에러 상세 메시지", example = "잘못된 요청입니다.")
        String message

) {
}
