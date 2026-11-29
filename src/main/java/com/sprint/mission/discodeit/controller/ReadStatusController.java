package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateBody;
import com.sprint.mission.discodeit.dto.response.ReadStatusResponse;
import com.sprint.mission.discodeit.dto.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.service.ReadStatusService;
import com.sprint.mission.discodeit.controller.api.ReadStatusApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/readStatuses")
@RequiredArgsConstructor
public class ReadStatusController implements ReadStatusApi {

    private final ReadStatusService readStatusService;

    @RequestMapping(
            method = RequestMethod.POST,
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @Override
    public ResponseEntity<ReadStatusResponse> create(
            @Valid @RequestBody ReadStatusCreateRequest request
    ) {
        ReadStatus readStatus = readStatusService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(readStatus.getId())
                .toUri();

        return ResponseEntity.created(location)
                .body(ReadStatusResponse.from(readStatus));
    }

    @RequestMapping(
            value = "/{readStatusId}",
            method = RequestMethod.PATCH,
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    @Override
    public ResponseEntity<ReadStatusResponse> update(
            @PathVariable("readStatusId") UUID readStatusId,
            @Valid @RequestBody ReadStatusUpdateBody request
    ) {
        ReadStatusUpdateRequest serviceRequest = new ReadStatusUpdateRequest(
                readStatusId,
                request.newLastReadAt()
        );

        readStatusService.update(serviceRequest);

        ReadStatus readStatus = readStatusService.findById(readStatusId);

        return ResponseEntity.ok(ReadStatusResponse.from(readStatus));
    }

    @RequestMapping(method = RequestMethod.GET)
    @Override
    public ResponseEntity<List<ReadStatusResponse>> findAllByUserId(
            @RequestParam("userId") UUID userId
    ) {
        List<ReadStatus> readStatuses = readStatusService.findAllByUserId(userId);

        return ResponseEntity.ok(readStatuses.stream().map(ReadStatusResponse::from).toList());
    }

}
