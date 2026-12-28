package com.sprint.mission.discodeit.controller.docs;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageFindAllRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.exception.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springdoc.core.annotations.ParameterObject;
import org.springdoc.core.converters.models.PageableAsQueryParam;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Message", description = "메세지")
public interface MessageControllerDocs {
    @Operation(summary = "채널의 메세지 목록 조회")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "메세지 전체 조회 성공"
            )
    })
    @PageableAsQueryParam
    @GetMapping
    ResponseEntity<PageResponse<MessageDto>> findMessagesByChannelIdWithCursor(@Valid @ModelAttribute MessageFindAllRequest pageRequest,
                                                                               @ParameterObject
                                                                               @PageableDefault(
                                                                                       size = 50,
                                                                                       page = 0,
                                                                                       sort = "createdAt",
                                                                                       direction = Sort.Direction.DESC
                                                                               )
                                                                               Pageable pageable);

    @Operation(summary = "메세지 생성")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "201",
                    description = "메세지 생성 성공"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "사용자 또는 채널을 찾을 수 없음",
                    content = @Content(schema = @Schema(
                            implementation = ErrorResponse.class
                    ))
            )
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<MessageDto> createMessage(@RequestPart(name = "attachments", required = false) List<MultipartFile> attachments,
                                             @Parameter(content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE))
                                             @Valid @RequestPart("messageCreateRequest") MessageCreateRequest createRequest);

    @Operation(summary = "메세지 내용 수정")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "메세지 내용 수정 성공"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "수정할 메세지를 찾을 수 없음",
                    content = @Content(schema = @Schema(
                            implementation = ErrorResponse.class
                    ))
            )
    })
    @PatchMapping("/{messageId}")
    ResponseEntity<MessageDto> updateMessage(@Parameter(description = "메세지 ID") @NotNull @PathVariable UUID messageId,
                                             @Valid @RequestBody MessageUpdateRequest updateRequest);

    @Operation(summary = "메세지 삭제")
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "204",
                    description = "메세지 삭제 성공"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "메세지를 찾을 수 없음",
                    content = @Content(schema = @Schema(
                            implementation = ErrorResponse.class
                    ))
            )
    })
    @DeleteMapping("/{messageId}")
    ResponseEntity<Void> deleteMessage(@Parameter(description = "메세지 ID") @NotNull @PathVariable UUID messageId);
}
