package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.docs.MessageControllerDocs;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageFindAllRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.service.MessageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/messages")
public class MessageController implements MessageControllerDocs {
    private final MessageService messageService;

    @GetMapping
    public ResponseEntity<PageResponse<MessageDto>> findMessagesByChannelIdWithCursor(@Valid @ModelAttribute MessageFindAllRequest pageRequest,
                                                                                      @PageableDefault(
                                                                                              size = 50,
                                                                                              page = 0,
                                                                                              sort = "createdAt",
                                                                                              direction = Sort.Direction.DESC
                                                                                      ) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(messageService.findMessagesByChannelIdWithCursor(pageRequest, pageable));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MessageDto> createMessage(@RequestPart(name = "attachments", required = false) List<MultipartFile> attachments,
                                                    @Valid @RequestPart("messageCreateRequest") MessageCreateRequest createRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(messageService.create(createRequest, attachments));
    }

    @PatchMapping("/{messageId}")
    public ResponseEntity<MessageDto> updateMessage(@NotNull @PathVariable UUID messageId,
                                                    @Valid @RequestBody MessageUpdateRequest updateRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(messageService.update(messageId, updateRequest));
    }

    @DeleteMapping("/{messageId}")
    public ResponseEntity<Void> deleteMessage(@NotNull @PathVariable UUID messageId) {
        messageService.delete(messageId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
