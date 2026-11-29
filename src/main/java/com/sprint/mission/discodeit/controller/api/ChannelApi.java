package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.request.PrivateChannelBody;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateBody;
import com.sprint.mission.discodeit.dto.response.ChannelListResponse;
import com.sprint.mission.discodeit.dto.response.ChannelResponse;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.dto.response.*;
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

@Tag(name = "Channel", description = "Channel API")
public interface ChannelApi {

    @Operation(summary = "공개 채널 생성")
    @ApiResponse(responseCode = "201", description = "리소스 생성 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<ChannelResponse> createChannel(
            PublicChannelCreateRequest request
    );

    @Operation(summary = "비공개 채널 생성")
    @ApiResponse(responseCode = "201", description = "리소스 생성 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<ChannelResponse> createPrivate(
            PrivateChannelBody request
    );

    @Operation(summary = "공개 채널 수정")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<ChannelResponse> update(
            UUID channelId,
            PublicChannelUpdateBody request
    );

    @Operation(summary = "채널 삭제")
    @ApiResponse(responseCode = "204", description = "삭제 성공, 응답 본문 없음", content = @Content)
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<Void> delete(
            UUID channelId
    );

    @Operation(summary = "사용자별 채널 목록 조회")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<List<ChannelListResponse>> findAllByUserId(
            UUID userId
    );

}
