package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.docs.MessageControllerDocs;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.message.*;
import com.sprint.mission.discodeit.service.MessageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("api/messages")
public class MessageController implements MessageControllerDocs {
    private final MessageService messageService;

    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<PageResponse<MessageDto>> findMessagesByChannelIdWithCursor(@Valid @ModelAttribute MessageFindAllRequest pageRequest,
                                                                                      @PageableDefault(
                                                                                              size = 50,
                                                                                              page = 0,
                                                                                              sort = "createdAt",
                                                                                              direction = Sort.Direction.DESC
                                                                                      ) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(this.messageService.findMessagesByChannelIdWithCursor(pageRequest, pageable));
    }

    @RequestMapping(
            method = RequestMethod.POST,
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<MessageDto> createMessage(@RequestPart(name = "attachments", required = false) List<MultipartFile> attachments,
                                                    @Valid @RequestPart("messageCreateRequest") MessageCreateRequest createRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.messageService.create(createRequest, attachments));
    }

    @RequestMapping(value = "/{messageId}", method = RequestMethod.PATCH)
    public ResponseEntity<MessageDto> updateMessage(@NotNull @PathVariable UUID messageId,
                                                    @RequestBody MessageUpdateRequest updateRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(this.messageService.update(messageId, updateRequest));
    }

    @RequestMapping(value = "/{messageId}", method = RequestMethod.DELETE)
    public ResponseEntity<Void> deleteMessage(@NotNull @PathVariable UUID messageId) {
        this.messageService.delete(messageId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
