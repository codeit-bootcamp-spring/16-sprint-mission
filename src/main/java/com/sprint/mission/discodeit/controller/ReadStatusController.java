package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.ReadStatusApi;
import com.sprint.mission.discodeit.dto.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.service.ReadStatusService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/readStatuses")
public class ReadStatusController implements ReadStatusApi {
    private final ReadStatusService readStatusService;

    public ReadStatusController(ReadStatusService readStatusService) {
        this.readStatusService = readStatusService;
    }

    @Override
    @PostMapping
    public ResponseEntity<ReadStatus> createReadStatus(@RequestBody ReadStatusCreateRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(readStatusService.create(request));
    }

    @Override
    @PatchMapping("/{readStatusId}")
    public ReadStatus updateReadStatus(@PathVariable UUID readStatusId,@RequestBody ReadStatusUpdateRequest request){
        ReadStatusUpdateRequest readStatusUpdateRequest = new ReadStatusUpdateRequest(readStatusId,request.newLastReadAt());
        return readStatusService.update(readStatusUpdateRequest);
    }

    @Override
    @GetMapping
    public List<ReadStatus> findAllReadStatuses(@RequestParam("userId")UUID userId){
        return readStatusService.findAllByUserId(userId);
    }
}
