package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.UserApi;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserDto;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusDto;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController implements UserApi {

    private final UserService userService;
    private final UserStatusService userStatusService;

    @Override
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<UserDto> create(
            @Valid @RequestPart("userCreateRequest") UserCreateRequest request,
            @RequestPart(value = "profile", required = false) MultipartFile profile
    ) throws IOException {
        log.debug("사용자 생성 요청 - hasProfile={}",
                profile != null && !profile.isEmpty());

        UserDto userDto = userService.createUser(request, profile);

        log.debug("사용자 생성 응답 - userId={}", userDto.id());

        return ResponseEntity.status(HttpStatus.CREATED).body(userDto);
    }

    @Override
    @GetMapping
    public ResponseEntity<List<UserDto>> findAll() {
        log.debug("사용자 목록 조회 요청");

        List<UserDto> userDtos = userService.findAllUsers();

        log.debug("사용자 목록 조회 응답 - count={}", userDtos.size());

        return ResponseEntity.ok(userDtos);
    }

    @Override
    @PatchMapping(
            value = "/{userId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<UserDto> update(
            @PathVariable UUID userId,
            @Valid @RequestPart("userUpdateRequest") UserUpdateRequest request,
            @RequestPart(value = "profile", required = false) MultipartFile profile
    ) throws IOException {
        log.debug("사용자 수정 요청 - userId={}, hasProfile={}",
                userId, profile != null && !profile.isEmpty());

        UserDto userDto = userService.updateUser(userId, request, profile);

        log.debug("사용자 수정 응답 - userId={}", userDto.id());

        return ResponseEntity.ok(userDto);
    }

    @Override
    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID userId
    ) {
        log.debug("사용자 삭제 요청 - userId={}", userId);

        userService.deleteUser(userId);

        log.debug("사용자 삭제 응답 - userId={}", userId);
    }

    @Override
    @PatchMapping("/{userId}/userStatus")
    public ResponseEntity<UserStatusDto> online(
            @PathVariable UUID userId,
            @Valid @RequestBody UserStatusUpdateRequest request
    ) {
        log.debug("사용자 상태 수정 요청 - userId={}", userId);

        UserStatusDto userStatusDto
                = userStatusService.updateUserStatusByUserId(userId, request);

        log.debug("사용자 상태 수정 응답 - userId={}", userId);

        return ResponseEntity.ok(userStatusDto);
    }
}
