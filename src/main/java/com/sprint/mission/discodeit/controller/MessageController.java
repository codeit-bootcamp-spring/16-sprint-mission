package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.MessageApi;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageDto;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.common.PageResponse;
import com.sprint.mission.discodeit.service.MessageService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/messages")
public class MessageController implements MessageApi {

    private final MessageService messageService;

    @Override
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MessageDto> create(
            @Valid @RequestPart("messageCreateRequest") MessageCreateRequest request,
            @RequestPart(value = "attachments", required = false) List<MultipartFile> attachments
    ) throws IOException {
        log.debug("메시지 생성 요청 - attachmentCount={}",
                attachments == null ? 0 : attachments.size());

        MessageDto messageDto =
                messageService.createMessage(request, attachments);

        log.debug("메시지 생성 응답 - messageId={}", messageDto.id());

        return ResponseEntity.status(HttpStatus.CREATED).body(messageDto);
    }

    @Override
    @GetMapping
    public ResponseEntity<PageResponse<MessageDto>> findAllChannelMessages(
            @RequestParam UUID channelId,
            @RequestParam(required = false) Instant cursor,
            @PageableDefault(
                    size = 50,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        log.debug("채널 메시지 목록 조회 요청 - channelId={}, cursor={}, size={}",
                channelId, cursor, pageable.getPageSize());

        PageResponse<MessageDto> messageDtoPageResponse =
                messageService.findAllMessagesByChannelId(channelId, cursor, pageable);

        log.debug("채널 메시지 목록 조회 응답 - channelId={}, count={}, hasNext={}",
                channelId,
                messageDtoPageResponse.content().size(),
                messageDtoPageResponse.hasNext());

        return ResponseEntity.ok(messageDtoPageResponse);
    }

    @Override
    @PatchMapping("/{messageId}")
    public ResponseEntity<MessageDto> update(
            @PathVariable UUID messageId,
            @RequestBody MessageUpdateRequest request
    ) {
        log.debug("메시지 수정 요청 - messageId={}", messageId);

        MessageDto messageDto =
                messageService.updateMessage(messageId, request);

        log.debug("메시지 수정 응답 - messageId={}", messageDto.id());

        return ResponseEntity.ok(messageDto);
    }

    @Override
    @DeleteMapping("/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID messageId
    ) {
        log.debug("메시지 삭제 요청 - messageId={}", messageId);

        messageService.deleteMessage(messageId);

        log.debug("메시지 삭제 응답 - messageId={}", messageId);
    }
}
