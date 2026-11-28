package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.controller.ReadStatusController.*;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.dto.response.*;
import com.sprint.mission.discodeit.exception.GlobalExceptionHandler.ErrorResponse;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Tag(name = "ReadStatus", description = "ReadStatus API")
public interface ReadStatusApi {

    @Operation(summary = "읽음 상태 생성")
    @ApiResponse(responseCode = "201", description = "리소스 생성 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<ReadStatusResponse> create(
            ReadStatusCreateRequest request
    );

    @Operation(summary = "읽음 상태 수정")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<ReadStatusResponse> update(
            UUID readStatusId,
            ReadStatusUpdateBody request
    );

    @Operation(summary = "사용자별 읽음 상태 조회")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<List<ReadStatusResponse>> findAllByUserId(
            UUID userId
    );

}
