package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.ErrorResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "BinaryContent", description = "파일 조회")
@RestController
@AllArgsConstructor
@RequestMapping("/api/binaryContents")
public class BinaryContentController {

    private final BinaryContentService binaryContentService;
    private final BinaryContentMapper binaryContentMapper;
    private final BinaryContentStorage binaryContentStorage;

    @Operation(summary = "단건 조회", description = "id로 파일 단건 조회")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "404", description = "해당 파일 존재하지 않음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{binaryContentId}")
    public ResponseEntity<BinaryContentDto.Response> getContent(@PathVariable("binaryContentId") UUID contentId) {
        BinaryContent binaryContent = binaryContentService.find(contentId);
        return ResponseEntity.ok().body(binaryContentMapper.toDto(binaryContent));
    }

    @Operation(summary = "다건 조회", description = "id 리스트를 통해 다건 조회")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "404", description = "해당 파일 존재하지 않음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping
    public ResponseEntity<List<BinaryContentDto.Response>> getContents(@RequestParam("binaryContentIds") List<UUID> contentIds) {
        List<BinaryContent> binaryContents = binaryContentService.findAllByIdIn(contentIds);
        return ResponseEntity.ok(binaryContentMapper.toDtoList(binaryContents));
    }

    @Operation(summary = "파일 다운로드", description = "id로 파일 원본을 다운로드")
    @ApiResponse(responseCode = "200", description = "다운로드 성공")
    @ApiResponse(responseCode = "404", description = "해당 파일 존재하지 않음",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<?> download(@PathVariable("binaryContentId") UUID contentId) {
        BinaryContent binaryContent = binaryContentService.find(contentId);
        return binaryContentStorage.download(binaryContentMapper.toDto(binaryContent));
    }
}
