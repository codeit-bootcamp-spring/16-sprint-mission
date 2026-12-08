package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;
import com.sprint.mission.discodeit.dto.response.PageResponse;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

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

@Tag(name = "Message", description = "Message API")
public interface MessageApi {

  @Operation(summary = "Message 생성")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "201", description = "Message가 성공적으로 생성됨",
                  content = @Content(schema = @Schema(implementation = MessageDto.class))
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "채널 또는 작성자를 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = {
                                  @ExampleObject(name = "channelNotFound",
                                          value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"Channel with id {channelId} does not exist\"}"),
                                  @ExampleObject(name = "authorNotFound",
                                          value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"Author with id {authorId} does not exist\"}")
                          }
                  )
          )
  })
  ResponseEntity<MessageDto> create(
          @Parameter(
                  description = "Message 생성 정보",
                  content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
          ) MessageCreateRequest messageCreateRequest,
          @Parameter(
                  description = "Message 첨부 파일들",
                  content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)
          ) List<MultipartFile> attachments
  );

  @Operation(summary = "Message 내용 수정")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "200", description = "Message가 성공적으로 수정됨",
                  content = @Content(schema = @Schema(implementation = MessageDto.class))
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "메시지를 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = @ExampleObject(
                                  value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"Message with id {messageId} not found\"}")
                  )
          )
  })
  ResponseEntity<MessageDto> update(
          @Parameter(description = "수정할 Message ID") UUID messageId,
          @Parameter(description = "수정할 Message 내용") MessageUpdateRequest request
  );

  @Operation(summary = "Message 삭제")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "204", description = "Message가 성공적으로 삭제됨"
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "메시지를 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = @ExampleObject(
                                  value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"Message with id {messageId} not found\"}")
                  )
          )
  })
  ResponseEntity<Void> delete(
          @Parameter(description = "삭제할 Message ID") UUID messageId
  );

  @Operation(summary = "Channel의 Message 목록 조회")
  @ApiResponse(responseCode = "200", description = "메시지 목록 조회 성공")
  ResponseEntity<PageResponse<MessageDto>> findAllByChannelId(
          @Parameter(description = "조회할 채널 ID") UUID channelId,
          @Parameter(description = "페이지 번호 (0부터 시작)") int page
  );
} 