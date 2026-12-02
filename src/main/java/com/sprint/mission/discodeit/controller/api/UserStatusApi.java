package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.data.UserStatusDto;
import com.sprint.mission.discodeit.dto.request.UserStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.UserStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "UserStatus", description = "사용자 온라인/오프라인 상태 상세 관리 API")
public interface UserStatusApi {
    @PostMapping
    ResponseEntity<UserStatusDto> createUserStatus(@RequestBody UserStatusCreateRequest request);

    @GetMapping("/{userStatusId}")
    ResponseEntity<UserStatusDto> getUserStatus(@PathVariable UUID userStatusId);

    @GetMapping
    ResponseEntity<List<UserStatusDto>> getAllUserStatuses();

    @PutMapping("/{userStatusId}")
    ResponseEntity updateUserStatus(@PathVariable UUID userStatusId, @RequestBody UserStatusUpdateRequest request);

    @PutMapping("/user/{userId}")
    ResponseEntity updateUserStatusByUserId(@PathVariable UUID userId, @RequestBody UserStatusUpdateRequest request);

    @DeleteMapping("/{userStatusId}")
    ResponseEntity deleteUserStatus(@PathVariable UUID userStatusId);
}