package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "BinaryContent", description = "첨부 파일 API")
public interface BinaryContentApi {

  @Operation(summary = "첨부 파일 조회")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "200", description = "첨부 파일 조회 성공",
                  content = @Content(schema = @Schema(implementation = BinaryContentDto.class))
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "첨부 파일 정보를 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = @ExampleObject(
                                  value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"BinaryContent with id {binaryContentId} not found\"}")
                  )
          )
  })
  ResponseEntity<BinaryContentDto> find(
          @Parameter(description = "조회할 첨부 파일 ID") UUID binaryContentId
  );

  @Operation(summary = "여러 첨부 파일 조회")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "200", description = "첨부 파일 목록 조회 성공",
                  content = @Content(array = @ArraySchema(schema = @Schema(implementation = BinaryContentDto.class)))
          )
  })
  ResponseEntity<List<BinaryContentDto>> findAllById(
          @Parameter(description = "조회할 첨부 파일 ID 목록") List<UUID> binaryContentIds
  );

  @Operation(summary = "파일 다운로드")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "200", description = "파일 다운로드 성공",
                  content = @Content(schema = @Schema(type = "string", format = "binary"))
          ),
          @ApiResponse(
                  responseCode = "400",
                  description = "첨부 파일 ID의 UUID 형식이 올바르지 않음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = @ExampleObject(
                                  value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"요청 파라미터 형식이 올바르지 않습니다: binaryContentId\"}")
                  )
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "첨부 파일 정보 또는 실제 파일을 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = {
                                  @ExampleObject(name = "metadataNotFound",
                                          value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"BinaryContent with id {binaryContentId} not found\"}"),
                                  @ExampleObject(name = "fileNotFound",
                                          value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"파일을 찾을 수 없습니다: {binaryContentId}\"}")
                          }
                  )
          )
  })
  ResponseEntity<?> download(UUID binaryContentId);
} 