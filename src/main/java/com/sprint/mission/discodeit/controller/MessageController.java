package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.MessagePart;
import com.sprint.mission.discodeit.dto.request.MessageUpdateBody;
import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.controller.api.MessageApi;
import com.sprint.mission.discodeit.dto.MessageCursor;
import com.sprint.mission.discodeit.dto.response.OffsetPageResponse;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import jakarta.servlet.http.Part;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController implements MessageApi {

    private static final long MAX_ATTACHMENT_BYTES = 1024L * 1024;

    private final MessageService messageService;
    private final MultipartJsonReader multipartJsonReader;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Override
    public ResponseEntity<MessageDto> create(
            @RequestPart("messageCreateRequest") Part jsonPart,
            @RequestPart(value = "attachments", required = false) List<MultipartFile> attachments
    ) throws IOException, BindException {
        MessagePart request = multipartJsonReader.readAndValidate(jsonPart, MessagePart.class);
        List<BinaryContentCreateRequest> files = new ArrayList<>();
        if (attachments != null) {
            for (MultipartFile attachment : attachments) {
                // Browsers can submit an empty placeholder when no file was selected.
                if (attachment.isEmpty() && (attachment.getOriginalFilename() == null
                        || attachment.getOriginalFilename().isBlank())) {
                    continue;
                }
                if (attachment.getSize() > MAX_ATTACHMENT_BYTES) {
                    throw new MaxUploadSizeExceededException(MAX_ATTACHMENT_BYTES);
                }
                files.add(new BinaryContentCreateRequest(
                        attachment.getOriginalFilename(),
                        attachment.getContentType(),
                        attachment.getBytes()
                ));
            }
        }

        MessageCreateRequest serviceRequest = new MessageCreateRequest(
                request.content(), request.channelId(), request.authorId(), files
        );
        MessageDto createdMessage = messageService.create(serviceRequest);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdMessage.id())
                .toUri();

        return ResponseEntity.created(location)
                .body(createdMessage);
    }

    @PatchMapping(value = "/{messageId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Override
    public ResponseEntity<MessageDto> update(
            @PathVariable("messageId") UUID messageId,
            @Valid @RequestBody MessageUpdateBody request
    ) {
        MessageUpdateRequest serviceRequest = new MessageUpdateRequest(
                messageId,
                request.newContent()
        );

        return ResponseEntity.ok(messageService.update(serviceRequest));
    }

    @DeleteMapping(value = "/{messageId}")
    @Override
    public ResponseEntity<Void> delete(
            @PathVariable("messageId") UUID messageId
    ) {
        messageService.delete(messageId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping(params = {"page", "!cursor", "!cursorId", "!cursor[createdAt]", "!cursor[id]"})
    @Override
    public ResponseEntity<OffsetPageResponse<MessageDto>> findAllByChannelId(
            @RequestParam("channelId") UUID channelId,
            @RequestParam("page") int page
    ) {
        return ResponseEntity.ok(messageService.findAllByChannelId(channelId, page));
    }

    @Override
    @GetMapping
    public ResponseEntity<PageResponse<MessageDto>> findAllByCursor(
            @RequestParam("channelId") UUID channelId,
            @RequestParam(value = "cursor", required = false) Instant cursor,
            @RequestParam(value = "cursorId", required = false) UUID cursorId,
            @RequestParam(value = "cursor[createdAt]", required = false) Instant frontendCursorCreatedAt,
            @RequestParam(value = "cursor[id]", required = false) UUID frontendCursorId,
            @RequestParam(value = "size", defaultValue = "50") int size
    ) {
        boolean hasFrontendCursor = frontendCursorCreatedAt != null || frontendCursorId != null;
        if (hasFrontendCursor && (cursor != null || cursorId != null)) {
            throw new IllegalArgumentException("커서 요청 형식은 하나만 사용해주세요.");
        }
        Instant createdAt = hasFrontendCursor ? frontendCursorCreatedAt : cursor;
        UUID id = hasFrontendCursor ? frontendCursorId : cursorId;
        if (createdAt == null && id != null) {
            throw new IllegalArgumentException("커서 ID를 사용하려면 작성 시각도 입력해주세요.");
        }
        MessageCursor position = createdAt == null ? null : new MessageCursor(createdAt, id);
        return ResponseEntity.ok(messageService.findAllByChannelId(channelId, position, size));
    }
}
