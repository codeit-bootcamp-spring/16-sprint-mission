package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.RegistrationPart;
import com.sprint.mission.discodeit.dto.request.StatusUpdateBody;
import com.sprint.mission.discodeit.dto.request.UpdatePart;
import com.sprint.mission.discodeit.dto.response.UserResponse;
import com.sprint.mission.discodeit.dto.UserCreateRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import com.sprint.mission.discodeit.controller.api.UserApi;
import jakarta.servlet.http.Part;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.*;

import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController implements UserApi {

    private final UserService userService;

    private final UserStatusService userStatusService;
    private final MultipartJsonReader multipartJsonReader;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Override
    public ResponseEntity<UserResponse> create(
            @RequestPart("userCreateRequest") Part jsonPart,
            @RequestPart(value = "profile", required = false) MultipartFile profile
    ) throws IOException, BindException {
        RegistrationPart request = multipartJsonReader.readAndValidate(jsonPart, RegistrationPart.class);
        BinaryContentCreateRequest profileImage = null;

        if (profile != null && !profile.isEmpty()) {
            profileImage = new BinaryContentCreateRequest(
                    profile.getOriginalFilename(),
                    profile.getContentType(),
                    profile.getBytes()
            );
        }

        UserCreateRequest serviceRequest = new UserCreateRequest(
                request.username(),
                request.email(),
                request.password(),
                profileImage
        );

        UserDto createdUser = userService.create(serviceRequest);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdUser.id())
                .toUri();

        return ResponseEntity.created(location)
                .body(new UserResponse(createdUser));
    }

    @PatchMapping(value = "/{userId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Override
    public ResponseEntity<UserDto> update(
            @PathVariable("userId") UUID userId,
            @Valid @RequestBody UserUpdateRequest request
    ) {
        UserUpdateRequest serviceRequest = new UserUpdateRequest(
                userId,
                request.username(),
                request.email(),
                request.password(),
                request.profileImage()
        );

        UserDto updatedUser = userService.update(serviceRequest);

        return ResponseEntity.ok(updatedUser);
    }

    @PatchMapping(value = "/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Override
    public ResponseEntity<UserResponse> updateWithProfile(
            @PathVariable("userId") UUID userId,
            @RequestPart("userUpdateRequest") Part jsonPart,
            @RequestPart(value = "profile", required = false) MultipartFile profile
    ) throws IOException, BindException {
        UpdatePart request = multipartJsonReader.readAndValidate(jsonPart, UpdatePart.class);
        BinaryContentCreateRequest profileImage = null;

        if (profile != null && !profile.isEmpty()) {
            profileImage = new BinaryContentCreateRequest(
                    profile.getOriginalFilename(),
                    profile.getContentType(),
                    profile.getBytes()
            );
        }

        // 수정 대상은 URL의 ID를 사용합니다. 이미지가 null이면 기존 프로필을 유지합니다.
        UserUpdateRequest serviceRequest = new UserUpdateRequest(
                userId,
                request.newUsername(),
                request.newEmail(),
                request.newPassword(),
                profileImage
        );

        return ResponseEntity.ok(new UserResponse(userService.update(serviceRequest)));
    }

    @DeleteMapping(value = "/{userId}")
    @Override
    public ResponseEntity<Void> delete(
            @PathVariable("userId") UUID userId
    ) {
        userService.delete(userId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Override
    public ResponseEntity<List<UserDto>> findAll() {

        List<UserDto> users = userService.findAll();

        return ResponseEntity.ok(users);
    }

    @PatchMapping(value = "/{userId}/userStatus", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Override
    public ResponseEntity<UserStatusDto> updateStatus(
            @PathVariable("userId") UUID userId,
            @Valid @RequestBody StatusUpdateBody request
    ) {
        return ResponseEntity.ok(userStatusService.updateByUserId(userId, request.newLastActiveAt()));
    }

}
