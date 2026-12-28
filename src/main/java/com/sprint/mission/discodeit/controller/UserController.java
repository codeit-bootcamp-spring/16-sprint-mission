package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.docs.UserControllerDocs;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.dto.user.UserCreateRequest;
import com.sprint.mission.discodeit.dto.user.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.userstatus.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.UserStatusService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/users")
public class UserController implements UserControllerDocs {
    private final UserService userService;
    private final UserStatusService userStatusService;

    @GetMapping
    public ResponseEntity<PageResponse<UserDto>> findAllUser(@RequestParam(required = false) Instant cursor,
                                                             @PageableDefault(
                                                                     size = 50,
                                                                     page = 0,
                                                                     sort = "createdAt",
                                                                     direction = Sort.Direction.DESC
                                                             ) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(userService.findAll(cursor, pageable));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserDto> createUser(
            @Valid
            @RequestPart("userCreateRequest") UserCreateRequest createRequest,
            @RequestPart(name = "profile", required = false) MultipartFile profileImage) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(createRequest, profileImage));
    }

    @PatchMapping(value = "/{userId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserDto> updateUser(@NotNull @PathVariable UUID userId,
                                              @Valid @RequestPart("userUpdateRequest") UserUpdateRequest updateRequest,
                                              @RequestPart(name = "profile", required = false) MultipartFile profileImage) {
        return ResponseEntity.status(HttpStatus.OK).body(userService.update(userId, updateRequest, profileImage));
    }

    @PatchMapping("/{userId}/userStatus")
    public ResponseEntity<UserStatusDto> updateUserStatus(@NotNull @PathVariable UUID userId,
                                                          @Valid @RequestBody UserStatusUpdateRequest updateRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(userStatusService.updateByUserId(userId, updateRequest));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUser(@NotNull @PathVariable UUID userId) {
        userService.delete(userId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
