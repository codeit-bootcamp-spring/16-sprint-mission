package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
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
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Tag(name = "메시지", description = "메시지 관리 API")
public interface MessageApi {

    @Operation(summary = "메시지 등록", description = "채널에 메시지를 등록하고 첨부파일이 있으면 함께 저장한 뒤 등록된 메시지 정보 반환")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "등록한 메시지 반환",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = MessageDto.class),
                            examples = @ExampleObject(value = """
                                    {
                                      "id": "2a3de7b2-39d4-4df3-8545-b253b6f6c413",
                                      "createdAt": "2026-11-16T05:30:00Z",
                                      "updatedAt": "2026-11-16T05:30:00Z",
                                      "content": "안녕하세요",
                                      "channelId": "6dd80dd7-c1b2-4690-ac2a-9f58aefda3a2",
                                      "author": {
                                        "id": "2141551d-6dd9-4deb-881a-e65be0472bcd",
                                        "username": "sprint5-test",
                                        "email": "sprint5-test@example.com",
                                        "profile": null,
                                        "online": true
                                      },
                                      "attachments": []
                                    }
                                    """))),
            @ApiResponse(responseCode = "404", description = "작성자나 채널을 찾을 수 없음",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class),
                            examples = @ExampleObject(value = "{\"code\":\"404\",\"message\":\"채널을 찾을 수 없음\"}")))
    })
    ResponseEntity<MessageDto> create(MessageCreateRequest request, List<MultipartFile> attachments);

    @Operation(summary = "메시지 수정", description = "메시지 ID로 메시지를 찾아 내용을 수정하고 수정된 메시지 정보 반환")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "수정한 메시지 반환",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = MessageDto.class))),
            @ApiResponse(responseCode = "404", description = "메시지나 작성자 또는 채널을 찾을 수 없음",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    MessageDto update(UUID messageId, MessageUpdateRequest request);

    @Operation(summary = "메시지 삭제", description = "메시지 ID로 메시지를 찾아 첨부파일과 함께 삭제")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "삭제 성공", content = @Content),
            @ApiResponse(responseCode = "404", description = "메시지나 채널을 찾을 수 없음",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    ResponseEntity<Void> delete(UUID messageId);

    @Operation(summary = "메시지 목록 조회", description = "채널 ID로 해당 채널에 등록된 메시지 목록 반환")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "채널의 메시지 목록 반환",
                    content = @Content(mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = MessageDto.class)))),
            @ApiResponse(responseCode = "404", description = "채널을 찾을 수 없음",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = CustomErrorResponse.class)))
    })
    List<MessageDto> findAllByChannelId(UUID channelId);
}