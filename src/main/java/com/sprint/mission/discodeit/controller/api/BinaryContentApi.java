package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.response.BinaryContentMetadataResponse;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.util.List;
import java.util.UUID;

@Tag(name = "BinaryContent", description = "BinaryContent API")
public interface BinaryContentApi {

    @Operation(summary = "파일 스트리밍 다운로드", description = "파일 원본을 전송합니다. 이미지 미리보기에도 사용할 수 있습니다.")
    @ApiResponse(responseCode = "200", description = "파일 원본 전송",
            content = @Content(schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "404", description = "파일 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<?> download(UUID binaryContentId);

    @Operation(summary = "첨부 파일 정보 조회",
            description = "파일 바이트 없이 메타데이터와 downloadUrl을 반환합니다. 파일 원본은 downloadUrl에서 다운로드하세요.")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    BinaryContentMetadataResponse findById(
            UUID binaryContentId
    );

    @Operation(summary = "첨부 파일 정보 목록 조회",
            description = "요청한 파일들의 메타데이터만 반환합니다. 파일 원본은 각 downloadUrl에서 개별 다운로드하세요.")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    List<BinaryContentMetadataResponse> findAllByIdIn(
            List<UUID> binaryContentIds
    );

}
