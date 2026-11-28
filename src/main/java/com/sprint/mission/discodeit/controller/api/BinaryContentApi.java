package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.controller.BinaryContentQueryController.*;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.dto.response.*;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;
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

@Tag(name = "BinaryContent", description = "BinaryContent API")
public interface BinaryContentApi {

    @Operation(summary = "첨부 파일 조회", deprecated = true,
            description = "과제 명세 호환용 Base64 JSON 응답입니다. 화면에서는 메타데이터와 스트리밍 API를 사용하세요.")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    BinaryContentResponse findById(
            UUID binaryContentId
    );

    @Operation(summary = "첨부 파일 목록 조회", deprecated = true,
            description = "과제 명세 호환용 Base64 JSON 목록입니다. 대용량 파일은 메타데이터 목록과 개별 스트리밍 API를 사용하세요.")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    List<BinaryContentResponse> findAllByIdIn(
            List<UUID> binaryContentIds
    );

}
