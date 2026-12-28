package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.UserDto;
import com.sprint.mission.discodeit.dto.response.UserStatusDto;
import com.sprint.mission.discodeit.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    @GetMapping
    public List<UserDto> findAll() {
        log.debug("사용자 목록 조회 요청");
        return service.findAll();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserDto> create(
        @Valid @RequestPart("userCreateRequest")
        UserCreateRequest request,
        @RequestPart(value = "profile", required = false)
        MultipartFile profile
    ) {
        log.debug("사용자 생성 요청");

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.create(request, profile));
    }

    @PatchMapping(
        value = "/{userId}",
        consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public UserDto update(
        @PathVariable UUID userId,
        @Valid @RequestPart("userUpdateRequest")
        UserUpdateRequest request,
        @RequestPart(value = "profile", required = false)
        MultipartFile profile
    ) {
        log.debug("사용자 수정 요청: userId={}", userId);
        return service.update(userId, request, profile);
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> delete(@PathVariable UUID userId) {
        log.debug("사용자 삭제 요청: userId={}", userId);
        service.delete(userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{userId}/userStatus")
    public UserStatusDto updateStatus(
        @PathVariable UUID userId,
        @Valid @RequestBody UserStatusUpdateRequest request
    ) {
        log.debug("접속 상태 수정 요청: userId={}", userId);
        return service.updateStatus(userId, request);
    }
}