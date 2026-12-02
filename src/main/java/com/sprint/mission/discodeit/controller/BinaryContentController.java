package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.exception.BinaryContentNotFoundException;
import com.sprint.mission.discodeit.exception.ErrorResponse;
import com.sprint.mission.discodeit.service.BinaryContentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Tag(name = "Binary Content", description = "첨부파일 API")
@RestController
@RequestMapping("/api/binaryContents")
@RequiredArgsConstructor
public class BinaryContentController {

    private final BinaryContentService binaryContentService;

    // 첨부파일 업로드
    @Operation(
            summary = "첨부파일 업로드",
            description = "파일을 업로드하고 파일 정보를 저장합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "첨부파일 업로드 성공",
                    content = @Content(
                            schema = @Schema(implementation = BinaryContentDto.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "잘못된 파일 요청",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<BinaryContentDto> create(
            @Parameter(description = "업로드할 파일")
            @RequestPart("file") MultipartFile file
    ) {
        BinaryContentDto binaryContent = binaryContentService.create(file);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(binaryContent);
    }

    // 여러 첨부파일 조회
    @Operation(
            summary = "첨부파일 목록 조회",
            description = "전달한 첨부파일 ID 목록에 해당하는 첨부파일 정보를 조회합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "첨부파일 목록 조회 성공"
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "첨부파일 ID 형식이 올바르지 않음",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping
    public ResponseEntity<List<BinaryContentDto>> findAll(
            @Parameter(
                    description = "조회할 첨부파일 ID 목록 (UUID)",
                    required = true
            )
            @RequestParam List<UUID> binaryContentIds
    ) {
        List<BinaryContentDto> binaryContents =
                binaryContentService.findAllByIdIn(binaryContentIds);

        return ResponseEntity.ok(binaryContents);
    }

    // 첨부파일 단건 조회
    @Operation(
            summary = "첨부파일 단건 조회",
            description = "지정한 첨부파일 정보를 조회합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "첨부파일 조회 성공",
                    content = @Content(
                            schema = @Schema(implementation = BinaryContentDto.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "첨부파일 정보를 찾을 수 없음",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/{binaryContentId}")
    public ResponseEntity<BinaryContentDto> findById(
            @Parameter(description = "조회할 첨부파일 ID (UUID)")
            @PathVariable UUID binaryContentId
    ) {
        BinaryContentDto binaryContent = binaryContentService
                .findById(binaryContentId)
                .orElseThrow(() ->
                        new BinaryContentNotFoundException(
                                "첨부파일 정보를 찾을 수 없습니다."
                        )
                );

        return ResponseEntity.ok(binaryContent);
    }

    // 첨부파일 다운로드
    @Operation(
            summary = "첨부파일 다운로드",
            description = "지정한 첨부파일을 다운로드합니다."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "첨부파일 다운로드 성공"
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "첨부파일 정보를 찾을 수 없음",
                    content = @Content(
                            schema = @Schema(implementation = ErrorResponse.class)
                    )
            )
    })
    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<?> download(
            @Parameter(description = "다운로드할 첨부파일 ID (UUID)")
            @PathVariable UUID binaryContentId
    ) {
        return binaryContentService.download(binaryContentId);
    }
}