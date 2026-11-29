package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.request.RegistrationPart;
import com.sprint.mission.discodeit.dto.request.StatusUpdateBody;
import com.sprint.mission.discodeit.dto.request.UpdatePart;
import com.sprint.mission.discodeit.dto.request.UserCreateMultipartBody;
import com.sprint.mission.discodeit.dto.request.UserUpdateMultipartRequest;
import com.sprint.mission.discodeit.dto.response.UserResponse;
import com.sprint.mission.discodeit.dto.*;
import com.sprint.mission.discodeit.dto.response.*;
import com.sprint.mission.discodeit.dto.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Tag(name = "User", description = "User API")
public interface UserApi {

    @Operation(
            summary = "사용자 등록",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(implementation = UserCreateMultipartBody.class),
                            encoding = @Encoding(name = "userCreateRequest", contentType = MediaType.APPLICATION_JSON_VALUE)
                    )
            )
    )
    @ApiResponse(responseCode = "201", description = "리소스 생성 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "413", description = "파일 또는 요청 전체 용량 제한 초과",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<UserResponse> create(
            RegistrationPart request,
            MultipartFile profile
    ) throws IOException;

    @Hidden
    ResponseEntity<UserDto> update(
            UUID userId,
            UserUpdateRequest request
    );

    @Operation(summary = "사용자 삭제")
    @ApiResponse(responseCode = "204", description = "삭제 성공, 응답 본문 없음", content = @Content)
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<Void> delete(
            UUID userId
    );

    @Operation(summary = "사용자 목록 조회")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    ResponseEntity<List<UserDto>> findAll();

    @Operation(summary = "사용자 온라인 상태 갱신")
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<UserStatusResponse> updateStatus(
            UUID userId,
            StatusUpdateBody request
    );

    @Operation(
            summary = "사용자 정보 및 프로필 수정",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
                            schema = @Schema(implementation = UserUpdateMultipartRequest.class),
                            encoding = @Encoding(name = "userUpdateRequest", contentType = MediaType.APPLICATION_JSON_VALUE)
                    )
            )
    )
    @ApiResponse(responseCode = "200", description = "처리 성공", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "잘못된 요청",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "대상을 찾을 수 없음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "413", description = "업로드 용량 초과",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    ResponseEntity<UserResponse> updateWithProfile(
            UUID userId,
            UpdatePart request,
            MultipartFile profile
    ) throws IOException;
}
