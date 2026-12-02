package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.docs.ReadStatusControllerDocs;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readStatus.*;
import com.sprint.mission.discodeit.service.basic.ReadStatusService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("api/readStatuses")
public class ReadStatusController implements ReadStatusControllerDocs {
    private final ReadStatusService readStatusService;

    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<PageResponse<ReadStatusDto>> findAllReadStatusByUserId(@Valid @ModelAttribute ReadStatusFindAllRequest findRequest,
                                                                                 @ParameterObject
                                                                                 @PageableDefault(
                                                                                         size = 50,
                                                                                         page = 0,
                                                                                         sort = "createdAt",
                                                                                         direction = Sort.Direction.DESC
                                                                                 ) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(this.readStatusService.findAllByUserId(findRequest, pageable));
    }

    @RequestMapping(method = RequestMethod.POST)
    public ResponseEntity<ReadStatusDto> createReadStatus(@Valid @RequestBody ReadStatusCreateRequest createRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.readStatusService.create(createRequest));
    }

    @RequestMapping(value = "/{readStatusId}", method = RequestMethod.PATCH)
    public ResponseEntity<ReadStatusDto> updateReadStatus(@NotNull @PathVariable UUID readStatusId,
                                                          @Valid @RequestBody ReadStatusUpdateRequest updateRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(this.readStatusService.update(readStatusId, updateRequest));
    }
}
