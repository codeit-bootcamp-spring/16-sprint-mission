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

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.Valid; // DTO의 유효성 검사를 실행하도록 지정
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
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

        long attachmentCount = attachments == null ? 0 : attachments.stream()
                .filter(file -> file != null && !file.isEmpty())
                .count();

        log.debug("메시지 생성 요청: channelId={}, authorId={}, attachmentCount={}",
                request.channelId(), request.authorId(), attachmentCount);

        MessageDto message = messageService.createMessage(request, attachments);
        return ResponseEntity.status(HttpStatus.CREATED).body(message);
    }

    @MessageReadDocs
    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<PageResponse<MessageDto>> findAllByChannelId(

            @Parameter(description = "조회할 Channel ID")
            @RequestParam UUID channelId,

            @Parameter(description = "이전 응답의 nextCursor.createdAt. 최초 및 날짜 단독 조회는 "
                    + "경계 시각의 메시지를 모두 포함하므로 size를 초과할 수 있습니다. 다음 요청에서도 page=0을 유지하세요.")
            @RequestParam(value = "cursor", required = false)
            Instant cursor,

            @Parameter(description = "nextCursor.id. 복합 커서 사용 시 이후에도 cursor와 함께 전달하세요.")
            @RequestParam(required = false)
            UUID cursorId,

            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "페이지 번호는 0 이상이어야 합니다.")
            int page,

            @RequestParam(defaultValue = "50")
            @Min(value = 1, message = "메시지 조회 크기는 1 이상 100 이하여야 합니다.")
            @Max(value = 100, message = "메시지 조회 크기는 1 이상 100 이하여야 합니다.")
            int size,

            @SortDefault(sort = "createdAt", direction = Sort.Direction.DESC)
            Sort sort) {

        Pageable pageable = PageRequest.of(page, size, sort);

        // 2. 요청받은 날짜형 또는 복합 커서 정보를 객체로 변환한다.
        MessageCursor messageCursor =
                messageCursorMapper.toCursor(cursor, cursorId);

        // 3. Service를 통해 커서 기반 메시지 목록을 조회한다.
        Slice<MessageDto> messageSlice =
                messageService.findAllByChannelId(
                        channelId,
                        messageCursor,
                        pageable
                );

        // 4. 요청한 size를 초과해도 실제로 반환할 마지막 메시지를 기준으로 다음 커서를 만든다.
        MessageCursor nextCursor =
                messageCursorMapper.toNextCursor(messageSlice);

        // 5. Slice 객체와 다음 커서를 공통 페이지네이션 응답 DTO로 변환한다.
        PageResponse<MessageDto> response =
                pageResponseMapper.fromSlice(messageSlice, nextCursor);

        // 6. 변환된 페이지네이션 응답을 반환한다.
        return ResponseEntity.ok(response);
    }

    @MessageUpdateDocs
    @RequestMapping(value = "/{messageId}", method = RequestMethod.PATCH)
    public MessageDto patchMessage(
            @Parameter(description = "수정할 Message ID")
            @PathVariable UUID messageId,
            @Valid @RequestBody MessageUpdateRequest request) {

        log.debug("메시지 수정 요청: messageId={}", messageId);
        return messageService.updateMessage(messageId, request);
    }

    @MessageDeleteDocs
    @RequestMapping(value = "/{messageId}", method = RequestMethod.DELETE)
    public ResponseEntity<Void> deleteMessage(
            @Parameter(description = "삭제할 Message ID")
            @PathVariable UUID messageId) {

        log.debug("메시지 삭제 요청: messageId={}", messageId);
        messageService.deleteMessage(messageId);
        return ResponseEntity.noContent().build();
    }
}
