package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.annotation.swagger.message.MessageCreateDocs;
import com.sprint.mission.discodeit.annotation.swagger.message.MessageDeleteDocs;
import com.sprint.mission.discodeit.annotation.swagger.message.MessageReadDocs;
import com.sprint.mission.discodeit.annotation.swagger.message.MessageUpdateDocs;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.cursor.MessageCursor;
import com.sprint.mission.discodeit.dto.request.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.mapper.MessageCursorMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.service.MessageService;

import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag; // API 그룹 이름과 설명
import jakarta.validation.Valid; // DTO의 유효성 검사를 실행하도록 지정
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
@Tag(name = "Message", description = "Message API")
public class MessageController {

    // 메시지의 비즈니스 로직을 처리하는 Service
    private final MessageService messageService;

    // 페이징 결과를 공통 응답 DTO로 변환하는 Mapper
    private final PageResponseMapper pageResponseMapper;

    // 메시지의 요청 커서 및 다음 조회 커서 생성을 담당하는 Mapper
    private final MessageCursorMapper messageCursorMapper;

    @MessageCreateDocs
    @RequestMapping(
            method = RequestMethod.POST, consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<MessageDto> postMessage(
            @Valid @RequestPart("messageCreateRequest") MessageCreateRequest request,
            @Parameter(description = "Message 첨부 파일들")
            @RequestPart(value = "attachments", required = false)
            List<MultipartFile> attachments) {

        MessageDto message = messageService.createMessage(request, attachments);
        return ResponseEntity.status(HttpStatus.CREATED).body(message);
    }

    @MessageReadDocs
    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<PageResponse<MessageDto>> findAllByChannelId(
            @Parameter(description = "조회할 Channel ID")
            @RequestParam UUID channelId,

            @Parameter(description = "커서의 메시지 생성 시각")
            @RequestParam(required = false) Instant cursorCreatedAt,

            @Parameter(description = "커서의 메시지 ID")
            @RequestParam(required = false) UUID cursorId,

            @Parameter(description = "조회할 메시지 개수")
            @RequestParam(defaultValue = "50") int size) {

        // 1. 요청받은 커서 정보를 복합 커서로 변환한다.
        MessageCursor cursor =
                messageCursorMapper.toCursor(cursorCreatedAt, cursorId);

        // 2. Service를 통해 커서 기반 메시지 목록을 조회한다.
        Slice<MessageDto> messageSlice =
                messageService.findAllByChannelId(channelId, cursor, size);

        // 3. 조회된 메시지 목록을 기준으로 다음 조회 커서를 생성한다.
        MessageCursor nextCursor =
                messageCursorMapper.toNextCursor(messageSlice);

        // 4. Slice 객체와 다음 커서를 공통 페이지네이션 응답 DTO로 변환한다.
        PageResponse<MessageDto> response =
                pageResponseMapper.fromSlice(messageSlice, nextCursor);

        // 5. 변환된 페이지네이션 응답을 반환한다.
        return ResponseEntity.ok(response);
    }

    @MessageUpdateDocs
    @RequestMapping(value = "/{messageId}", method = RequestMethod.PATCH)
    public MessageDto patchMessage(
            @Parameter(description = "수정할 Message ID")
            @PathVariable UUID messageId,
            @Valid @RequestBody MessageUpdateRequest request) {

        return messageService.updateMessage(messageId, request);
    }

    @MessageDeleteDocs
    @RequestMapping(value = "/{messageId}", method = RequestMethod.DELETE)
    public ResponseEntity<Void> deleteMessage(
            @Parameter(description = "삭제할 Message ID")
            @PathVariable UUID messageId) {

        messageService.deleteMessage(messageId);
        return ResponseEntity.noContent().build();
    }
}
