package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.BinaryContentApi;
import com.sprint.mission.discodeit.dto.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/binaryContents")
public class BinaryContentController implements BinaryContentApi {

    private final BinaryContentService binaryContentService;
    private final BinaryContentStorage binaryContentStorage;

    @Override
    @GetMapping("/{binaryContentId}")
    public ResponseEntity<BinaryContentDto> findById(
            @PathVariable UUID binaryContentId
    ) {
        log.debug("파일 정보 조회 요청 - binaryContentId={}", binaryContentId);

        BinaryContentDto binaryContentDto =
                binaryContentService.find(binaryContentId);

        log.debug("파일 정보 조회 응답 - binaryContentId={}", binaryContentDto.id());

        return ResponseEntity.ok(binaryContentDto);
    }

    @Override
    @GetMapping
    public ResponseEntity<List<BinaryContentDto>> findAllByIds(
            @RequestParam List<UUID> binaryContentIds
    ) {
        log.debug("파일 목록 조회 요청 - binaryContentIds={}", binaryContentIds);

        List<BinaryContentDto> binaryContentDtos =
                binaryContentService.findAllById(binaryContentIds);

        log.debug("파일 목록 조회 응답 - binaryContentIds={}, count={}",
                binaryContentDtos.stream().map(BinaryContentDto::id).toList(),
                binaryContentDtos.size());

        return ResponseEntity.ok(binaryContentDtos);
    }

    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<?> download(
            @PathVariable UUID binaryContentId
    ) {

        log.debug("파일 다운로드 요청 - binaryContentId={}", binaryContentId);

        BinaryContentDto binaryContentDto =
                binaryContentService.find(binaryContentId);

        ResponseEntity<?> response =
                binaryContentStorage.download(binaryContentDto);

        log.debug("파일 다운로드 응답 - binaryContentId={}, status={}",
                binaryContentDto.id(), response.getStatusCode());

        return response;
    }
}