package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.ReadStatusApi;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.service.ReadStatusService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/readStatuses")
public class ReadStatusController implements ReadStatusApi {

    private final ReadStatusService readStatusService;

    @Override
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReadStatusDto create(
            @Valid @RequestBody ReadStatusCreateRequest request
    ) {
        return readStatusService.createReadStatus(request);
    }

    @Override
    @PatchMapping("/{readStatusId}")
    public ReadStatusDto update(
            @PathVariable UUID readStatusId,
            @Valid @RequestBody ReadStatusUpdateRequest request
    ) {
        return readStatusService.updateReadStatus(readStatusId, request);
    }

    @Override
    @GetMapping
    public List<ReadStatusDto> findAllUserReadStatuses(
            @RequestParam UUID userId
    ) {
        return readStatusService.findAllReadStatusesByUserId(userId);
    }
}
