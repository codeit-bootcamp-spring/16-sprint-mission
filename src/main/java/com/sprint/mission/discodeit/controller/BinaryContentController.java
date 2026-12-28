package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import com.sprint.mission.discodeit.service.BinaryContentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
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
public class BinaryContentController {

    private final BinaryContentService service;

    @GetMapping
    public List<BinaryContentDto> findAllByIdIn(
        @RequestParam List<UUID> binaryContentIds
    ) {
        log.debug("파일 메타데이터 목록 조회 요청");
        return service.findAllByIdIn(binaryContentIds);
    }

    @GetMapping("/{binaryContentId}")
    public BinaryContentDto find(@PathVariable UUID binaryContentId) {
        log.debug("파일 메타데이터 조회: fileId={}", binaryContentId);
        return service.find(binaryContentId);
    }

    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<? extends Resource> download(
        @PathVariable UUID binaryContentId
    ) {
        log.info("파일 다운로드 요청: fileId={}", binaryContentId);
        return service.download(binaryContentId);
    }
}