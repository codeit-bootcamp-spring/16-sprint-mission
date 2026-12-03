package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.exception.CustomErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

@Tag(name = "파일", description = "파일 정보 조회 및 다운로드 API")
public interface BinaryContentApi {

    @Operation(summary = "파일 다운로드", description = "파일 ID로 조회한 파일을 원본 이름으로 다운로드")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "원본 파일 반환",
                    content = @Content(mediaType = "application/octet-stream",
                            schema = @Schema(type = "string", format = "binary"))),
            @ApiResponse(responseCode = "400", description = "파일 ID의 UUID 형식이 잘못된 경우",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "파일을 찾을 수 없는 경우",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class),
                            examples = @ExampleObject(value = "{\"code\":\"404\",\"message\":\"파일을 찾을 수 없음\"}")))
    })
    ResponseEntity<byte[]> getBinaryContent(UUID binaryContentId);

    @Operation(summary = "여러 파일 정보 조회", description = "요청한 파일 ID 중 저장된 파일 정보만 목록으로 반환")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "파일 목록을 반환하고 일치하는 파일이 없으면 빈 배열 반환",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = BinaryContentDto.class)))),
            @ApiResponse(responseCode = "400", description = "파일 ID 목록이 누락되었거나 UUID 형식이 잘못된 경우")
    })
    ResponseEntity<List<BinaryContentDto>> getAllBinaryContents(List<UUID> binaryContentIds);

    @Operation(summary = "단일 파일 정보 조회", description = "파일 ID에 해당하는 파일 정보를 JSON으로 반환")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "파일 ID, 이름, 크기, 콘텐츠 타입 반환",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = BinaryContentDto.class))),
            @ApiResponse(responseCode = "400", description = "파일 ID의 UUID 형식이 잘못된 경우",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "파일을 찾을 수 없는 경우",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class),
                            examples = @ExampleObject(value = "{\"code\":\"404\",\"message\":\"파일을 찾을 수 없음\"}")))
    })
    ResponseEntity<BinaryContentDto> find(UUID binaryContentId);
}