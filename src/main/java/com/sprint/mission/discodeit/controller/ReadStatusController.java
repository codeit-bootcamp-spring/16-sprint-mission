package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.ReadStatusApi;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.service.ReadStatusService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/readStatuses")
public class ReadStatusController implements ReadStatusApi {

    private final ReadStatusService readStatusService;

    @Override
    @PostMapping
    public ResponseEntity<ReadStatusDto> create(
            @Valid @RequestBody ReadStatusCreateRequest request
    ) {
        log.debug("읽음 상태 생성 요청 - channelId={}", request.channelId());

        ReadStatusDto readStatusDto =
                readStatusService.createReadStatus(request);

        log.debug("읽음 상태 생성 응답 - readStatusId={}", readStatusDto.id());

        return ResponseEntity.status(HttpStatus.CREATED).body(readStatusDto);
    }

    @Override
    @PatchMapping("/{readStatusId}")
    public ResponseEntity<ReadStatusDto> update(
            @PathVariable UUID readStatusId,
            @Valid @RequestBody ReadStatusUpdateRequest request
    ) {
        log.debug("읽음 상태 수정 요청 - readStatusId={}", readStatusId);

        ReadStatusDto readStatusDto =
                readStatusService.updateReadStatus(readStatusId, request);

        log.debug("읽음 상태 수정 응답 - readStatusId={}", readStatusDto.id());

        return ResponseEntity.ok(readStatusDto);
    }

    @Override
    @GetMapping
    public ResponseEntity<List<ReadStatusDto>> findAllUserReadStatuses(
            @RequestParam UUID userId
    ) {
        log.debug("사용자 읽음 상태 목록 조회 요청 - userId={}", userId);

        List<ReadStatusDto> readStatusDtos =
                readStatusService.findAllReadStatusesByUserId(userId);

        log.debug("사용자 읽음 상태 목록 조회 응답 - userId={}, count={}",
                userId, readStatusDtos.size());

        return ResponseEntity.ok(readStatusDtos);
    }
}
