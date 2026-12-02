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
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.Part;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/messages")
@RequiredArgsConstructor
public class MessageController implements MessageApi {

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

    @GetMapping(params = {"page", "pagination!=cursor"})
    @Override
    public ResponseEntity<OffsetPageResponse<MessageDto>> findAllByChannelId(
            @RequestParam("channelId") UUID channelId,
            @RequestParam("page") int page
    ) {
        return ResponseEntity.ok(messageService.findAllByChannelId(channelId, page));
    }

    @Override
    @GetMapping(params = "pagination=cursor")
    public ResponseEntity<PageResponse<MessageDto>> findAllByCursor(
            @RequestParam("channelId") UUID channelId,
            @RequestParam(value = "cursorCreatedAt", required = false) Instant cursorCreatedAt,
            @RequestParam(value = "cursorId", required = false) UUID cursorId
    ) {
        if ((cursorCreatedAt == null) != (cursorId == null)) {
            throw new IllegalArgumentException("cursorCreatedAt과 cursorId를 함께 입력해주세요.");
        }
        MessageCursor cursor = cursorCreatedAt == null ? null : new MessageCursor(cursorCreatedAt, cursorId);
        return ResponseEntity.ok(messageService.findAllByChannelId(channelId, cursor));
    }

    @Hidden
    @GetMapping(params = {"!page", "pagination!=cursor"})
    public ResponseEntity<List<MessageDto>> findRecentMessages(
            @RequestParam("channelId") UUID channelId
    ) {
        List<MessageDto> messages = new ArrayList<>(messageService.findAllByChannelId(channelId, 0).content());
        Collections.reverse(messages);
        return ResponseEntity.ok(messages);
    }
}
