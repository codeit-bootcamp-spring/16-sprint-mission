package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.data.ReadStatusDto;
import com.sprint.mission.discodeit.dto.request.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.ReadStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "ReadStatus", description = "사용자별 채널 메시지 읽음 상태 관리 API")
public interface ReadStatusApi {
    @PostMapping
    ResponseEntity<ReadStatusDto> createReadStatus(@RequestBody ReadStatusCreateRequest request);

    @PatchMapping("/{readStatusId}")
    ResponseEntity<ReadStatusDto> updateReadStatus(@PathVariable UUID readStatusId, @RequestBody ReadStatusUpdateRequest request);

    @GetMapping
    ResponseEntity<List<ReadStatusDto>> findAllByUserId(@RequestParam UUID userId);
}