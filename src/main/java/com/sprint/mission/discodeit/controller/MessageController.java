package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/messages")
public class MessageController {

    private final MessageService service;

    @GetMapping
    public PageResponse<MessageDto> findAllByChannelId(
        @RequestParam UUID channelId,
        @RequestParam(required = false) String cursor,
        @PageableDefault(
            size = 50,
            sort = {"createdAt", "id"},
            direction = Sort.Direction.DESC
        )
        Pageable pageable
    ) {
        log.debug("메시지 조회 요청: channelId={}", channelId);
        return service.findAllByChannelId(channelId, cursor, pageable);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MessageDto> create(
        @Valid @RequestPart("messageCreateRequest")
        MessageCreateRequest request,
        @RequestPart(value = "attachments", required = false)
        List<MultipartFile> attachments
    ) {
        log.debug("메시지 생성 요청: channelId={}", request.channelId());

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.create(request, attachments));
    }

    @PatchMapping("/{messageId}")
    public MessageDto update(
        @PathVariable UUID messageId,
        @Valid @RequestBody MessageUpdateRequest request
    ) {
        log.debug("메시지 수정 요청: messageId={}", messageId);
        return service.update(messageId, request);
    }

    @DeleteMapping("/{messageId}")
    public ResponseEntity<Void> delete(@PathVariable UUID messageId) {
        log.debug("메시지 삭제 요청: messageId={}", messageId);
        service.delete(messageId);
        return ResponseEntity.noContent().build();
    }
}