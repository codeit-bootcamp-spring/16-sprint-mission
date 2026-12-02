package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.docs.UserControllerDocs;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.UserStatusDto;
import com.sprint.mission.discodeit.dto.user.*;
import com.sprint.mission.discodeit.dto.userStatus.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.service.basic.UserStatusService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("api/users")
public class UserController implements UserControllerDocs {
    private final UserService userService;
    private final UserStatusService userStatusService;

    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<PageResponse<UserDto>> findAllUser(@RequestParam(required = false) Instant cursor,
                                                             @PageableDefault(
                                                                     size = 50,
                                                                     page = 0,
                                                                     sort = "createdAt",
                                                                     direction = Sort.Direction.DESC
                                                             ) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(this.userService.findAll(cursor, pageable));
    }

    @RequestMapping(
            method = RequestMethod.POST,
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserDto> createUser(
            @Valid
            @RequestPart("userCreateRequest") UserCreateRequest createRequest,
            @RequestPart(name = "profile", required = false) MultipartFile profileImage) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.userService.create(createRequest, profileImage));
    }

    @RequestMapping(
            value = "/{userId}",
            method = RequestMethod.PATCH,
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserDto> updateUser(@NotNull @PathVariable UUID userId,
                                              @Valid @RequestPart("userUpdateRequest") UserUpdateRequest updateRequest,
                                              @RequestPart(name = "profile", required = false) MultipartFile profileImage) {
        return ResponseEntity.status(HttpStatus.OK).body(this.userService.update(userId, updateRequest, profileImage));
    }

    @RequestMapping(
            value = "/{userId}/userStatus",
            method = RequestMethod.PATCH)
    public ResponseEntity<UserStatusDto> updateUserStatus(@NotNull @PathVariable UUID userId,
                                                          @Valid @RequestBody UserStatusUpdateRequest updateRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(this.userStatusService.updateByUserId(userId, updateRequest));
    }

    @RequestMapping(value = "/{userId}", method = RequestMethod.DELETE)
    public ResponseEntity<Void> deleteUser(@NotNull @PathVariable UUID userId) {
        this.userService.delete(userId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
