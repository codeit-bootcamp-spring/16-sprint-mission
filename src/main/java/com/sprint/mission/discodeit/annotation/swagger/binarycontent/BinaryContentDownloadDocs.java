package com.sprint.mission.discodeit.annotation.swagger.binarycontent;

import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(summary = "파일 다운로드")
@ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "파일 다운로드 성공",
                content = @Content(
                        mediaType = "*/*",
                        schema = @Schema(
                                type = "string",
                                format = "binary"
                        )
                )
        ),
        @ApiResponse(
                responseCode = "404",
                description = "첨부 파일 또는 저장된 바이너리 파일을 찾을 수 없음",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = {
                                @ExampleObject(
                                        name = "메타데이터 없음",
                                        value = "{\"message\":\"바이너리 콘텐츠를 찾을 수 없습니다.\"}"
                                ),
                                @ExampleObject(
                                        name = "실제 바이너리 파일 없음",
                                        value = "{\"message\":\"저장된 바이너리 파일을 찾을 수 없습니다.\"}"
                                )
                        }
                )
        ),
        @ApiResponse(
                responseCode = "500",
                description = "바이너리 파일을 읽는 과정에서 서버 내부 오류 발생",
                content = @Content(
                        mediaType = "application/json",
                        schema = @Schema(
                                implementation = ErrorResponse.class
                        ),
                        examples = @ExampleObject(
                                value = "{\"message\":\"바이너리 데이터를 읽을 수 없습니다.\"}"
                        )
                )
        )
})
public @interface BinaryContentDownloadDocs {
}
