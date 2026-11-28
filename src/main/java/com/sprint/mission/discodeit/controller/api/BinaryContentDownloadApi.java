package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.response.BinaryContentMetadataResponse;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

@Tag(name = "BinaryContent")
public interface BinaryContentDownloadApi {

    @Operation(summary = "파일 스트리밍 다운로드", description = "파일 원본을 전송합니다. 이미지 미리보기에도 사용할 수 있습니다.")
    @ApiResponse(responseCode = "200", description = "파일 원본 전송",
            content = @Content(schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "404", description = "파일 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<Resource> download(UUID binaryContentId);

    @Operation(summary = "파일 메타데이터 조회", description = "파일 바이트 없이 이름, 크기, 타입과 다운로드 주소를 반환합니다.")
    @ApiResponse(responseCode = "200", description = "메타데이터 조회 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "파일 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    BinaryContentMetadataResponse metadata(UUID binaryContentId);

    @Operation(summary = "파일 메타데이터 목록 조회", description = "요청한 파일들의 정보만 반환하고 파일 내용은 다운로드 주소에서 받습니다.")
    @ApiResponse(responseCode = "200", description = "메타데이터 목록", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 ID 목록",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    List<BinaryContentMetadataResponse> metadataList(List<UUID> binaryContentIds);
}
