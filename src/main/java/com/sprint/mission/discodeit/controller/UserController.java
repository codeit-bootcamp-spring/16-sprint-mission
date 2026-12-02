package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.UserApi;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.UserStatus;

import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
public class UserController implements UserApi {
    private final UserService userService;
    private final UserStatusService userStatusService;

    public UserController(UserService userService, UserStatusService userStatusService) {
        this.userService = userService;
        this.userStatusService = userStatusService;
    }
    @Override
    @GetMapping
    public ResponseEntity<List<UserDto>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    @Override
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserResponse> create(@RequestPart("userCreateRequest") UserCreateRequest request, @RequestPart(value = "profile", required = false)
    MultipartFile profile) {
        User user = userService.create(request, profile);
        UserResponse response = new UserResponse(user.getId(), user.getCreatedAt(), user.getUpdatedAt(), user.getUsername(), user.getEmail(), user.getProfileId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Override
    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> delete(@PathVariable UUID userId){
        userService.delete(userId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PatchMapping(value = "/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserResponse update(@PathVariable UUID userId,@RequestPart("userUpdateRequest") UserUpdateRequest request,
                               @RequestPart(value = "profile", required = false)MultipartFile profile) {
        User user = userService.update(new UserUpdateRequest(userId, request.newUsername(),
                request.newPassword(), request.newEmail()), profile);
        return new UserResponse(user.getId(), user.getCreatedAt(), user.getUpdatedAt(),
                user.getUsername(), user.getEmail(), user.getProfileId());
    }

    @Override
    @PatchMapping("/{userId}/userStatus")
    public UserStatus onlineStatus(@PathVariable UUID userId, @RequestBody UserActivityRequest request)
    {
        if (request.newLastActiveAt() == null) {
            throw new InvalidRequestException("newLastActiveAt은 필수입니다");
        }

        return userStatusService.updateByUserId(userId, request.newLastActiveAt());
    }
}
