package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ReadStatusDto;
import com.sprint.mission.discodeit.service.ReadStatusService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/readStatuses")
public class ReadStatusController {

    private final ReadStatusService service;

    @GetMapping
    public List<ReadStatusDto> findAllByUserId(@RequestParam UUID userId) {
        log.debug("읽음 상태 조회 요청: userId={}", userId);
        return service.findAllByUserId(userId);
    }

    @PostMapping
    public ResponseEntity<ReadStatusDto> create(
        @Valid @RequestBody ReadStatusCreateRequest request
    ) {
        log.debug("읽음 상태 생성 요청");

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.create(request));
    }

    @PatchMapping("/{readStatusId}")
    public ReadStatusDto update(
        @PathVariable UUID readStatusId,
        @Valid @RequestBody ReadStatusUpdateRequest request
    ) {
        log.debug("읽음 상태 수정 요청: readStatusId={}", readStatusId);
        return service.update(readStatusId, request);
    }
}