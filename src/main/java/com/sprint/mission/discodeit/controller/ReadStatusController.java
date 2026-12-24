package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.annotation.swagger.readstatus.ReadStatusCreateDocs;
import com.sprint.mission.discodeit.annotation.swagger.readstatus.ReadStatusFindByUserIdDocs;
import com.sprint.mission.discodeit.annotation.swagger.readstatus.ReadStatusUpdateDocs;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.service.ReadStatusService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid; // DTO의 유효성 검사를 실행하도록 지정
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/readStatuses")
@RequiredArgsConstructor
@Tag(name = "ReadStatus", description = "Message 읽음 상태 API")
public class ReadStatusController {

    // 채널별 메시지 읽음 상태의 생성, 조회 및 수정을 담당하는 Service
    private final ReadStatusService readStatusService;

    @ReadStatusCreateDocs
    @RequestMapping(method = RequestMethod.POST)
    public ResponseEntity<ReadStatusDto> postReadStatus(
            @Valid @RequestBody ReadStatusCreateRequest request) {

        ReadStatusDto readStatusDto = readStatusService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(readStatusDto);
    }

    @ReadStatusFindByUserIdDocs
    @RequestMapping(method = RequestMethod.GET)
    public List<ReadStatusDto> findAllByUserId(
            @Parameter(description = "조회할 User ID", required = true)
            @RequestParam UUID userId) {
        return readStatusService.findAllByUserId(userId);
    }

    @ReadStatusUpdateDocs
    @RequestMapping(value = "/{readStatusId}", method = RequestMethod.PATCH)
    public ReadStatusDto patchReadStatus(
            @Parameter(description = "수정할 읽음 상태 ID", required = true)
            @PathVariable UUID readStatusId,
            @Valid @RequestBody ReadStatusUpdateRequest request) {

        return readStatusService.update(readStatusId, request);
    }
}
