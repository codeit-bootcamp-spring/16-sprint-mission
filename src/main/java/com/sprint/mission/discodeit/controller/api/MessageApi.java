package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.request.MessageCreateMultipartBody;
import com.sprint.mission.discodeit.dto.request.MessageUpdateBody;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.dto.response.*;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.Part;
import org.springframework.validation.BindException;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Tag(name = "Message", description = "Message API")
public interface MessageApi {

    @Operation(summary = "메시지 내용 수정")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<MessageDto> update(
            UUID messageId,
            MessageUpdateBody request
    );

    @Operation(summary = "메시지 삭제")
    @ApiResponse(responseCode = "204", description = "삭제 성공, 응답 본문 없음", content = @Content)
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<Void> delete(
            UUID messageId
    );

    @Operation(summary = "채널별 메시지 목록 조회")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<OffsetPageResponse<MessageDto>> findAllByChannelId(UUID channelId, int page);

    @Operation(summary = "채널별 메시지 커서 조회")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    ResponseEntity<PageResponse<MessageDto>> findAllByCursor(
            UUID channelId, Instant cursor, UUID cursorId,
            Instant frontendCursorCreatedAt, UUID frontendCursorId, int size
    );

    @Operation(
            summary = "메시지 생성",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(implementation = MessageCreateMultipartBody.class),
                            encoding = @Encoding(name = "messageCreateRequest", contentType = MediaType.APPLICATION_JSON_VALUE)
                    )
            )
    )
    @ApiResponse(responseCode = "201", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "413", description = "업로드 용량 초과",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "500", description = "파일 읽기 또는 저장소 처리 실패",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<MessageDto> create(
            Part jsonPart,
            List<MultipartFile> attachments
    ) throws IOException, BindException;
}
