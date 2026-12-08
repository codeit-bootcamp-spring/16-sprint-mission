package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.data.UserStatusDto;
import com.sprint.mission.discodeit.dto.request.UserCreateRequest;
import com.sprint.mission.discodeit.dto.request.UserStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.request.UserUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "User", description = "User API")
public interface UserApi {

  @Operation(summary = "User 등록")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "201", description = "User가 성공적으로 생성됨",
                  content = @Content(schema = @Schema(implementation = UserDto.class))
          ),
          @ApiResponse(
                  responseCode = "400",
                  description = "이미 사용 중인 이메일 또는 사용자명",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = {
                                  @ExampleObject(name = "duplicateEmail",
                                          value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"User with email tester@example.com already exists\"}"),
                                  @ExampleObject(name = "duplicateUsername",
                                          value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"User with username tester already exists\"}")
                          }
                  )
          )
  })
  ResponseEntity<UserDto> create(
          @Parameter(
                  description = "User 생성 정보",
                  content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE)
          ) UserCreateRequest userCreateRequest,
          @Parameter(
                  description = "User 프로필 이미지",
                  content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE)
          ) MultipartFile profile
  );

  @Operation(summary = "User 정보 수정")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "200", description = "User 정보가 성공적으로 수정됨",
                  content = @Content(schema = @Schema(implementation = UserDto.class))
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "사용자를 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = @ExampleObject(
                                  value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"User with id {userId} not found\"}")
                  )
          ),
          @ApiResponse(
                  responseCode = "400",
                  description = "이미 사용 중인 이메일 또는 사용자명",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = {
                                  @ExampleObject(name = "duplicateEmail",
                                          value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"User with email tester@example.com already exists\"}"),
                                  @ExampleObject(name = "duplicateUsername",
                                          value = "{\"code\":\"INVALID_REQUEST\",\"message\":\"User with username tester already exists\"}")
                          }
                  )
          )
  })
  ResponseEntity<UserDto> update(
          @Parameter(description = "수정할 User ID") UUID userId,
          @Parameter(description = "수정할 User 정보") UserUpdateRequest userUpdateRequest,
          @Parameter(description = "수정할 User 프로필 이미지") MultipartFile profile
  );

  @Operation(summary = "User 삭제")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "204",
                  description = "User가 성공적으로 삭제됨"
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "사용자를 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = @ExampleObject(
                                  value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"User with id {userId} not found\"}")
                  )
          )
  })
  ResponseEntity<Void> delete(
          @Parameter(description = "삭제할 User ID") UUID userId
  );

  @Operation(summary = "전체 User 목록 조회")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "200", description = "User 목록 조회 성공",
                  content = @Content(array = @ArraySchema(schema = @Schema(implementation = UserDto.class)))
          )
  })
  ResponseEntity<List<UserDto>> findAll();

  @Operation(summary = "User 온라인 상태 업데이트")
  @ApiResponses(value = {
          @ApiResponse(
                  responseCode = "200", description = "User 온라인 상태가 성공적으로 업데이트됨",
                  content = @Content(schema = @Schema(implementation = UserStatusDto.class))
          ),
          @ApiResponse(
                  responseCode = "404",
                  description = "해당 사용자의 상태를 찾을 수 없음",
                  content = @Content(
                          mediaType = "application/json",
                          schema = @Schema(implementation = ErrorResponse.class),
                          examples = @ExampleObject(
                                  value = "{\"code\":\"RESOURCE_NOT_FOUND\",\"message\":\"UserStatus with userId {userId} not found\"}")
                  )
          )
  })
  ResponseEntity<UserStatusDto> updateUserStatusByUserId(
          @Parameter(description = "상태를 변경할 User ID") UUID userId,
          @Parameter(description = "변경할 User 온라인 상태 정보") UserStatusUpdateRequest request
  );
}
