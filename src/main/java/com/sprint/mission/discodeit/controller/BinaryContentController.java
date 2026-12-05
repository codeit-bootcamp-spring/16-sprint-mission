package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.response.BinaryContentDto;
import com.sprint.mission.discodeit.service.BinaryContentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/binaryContents")
public class BinaryContentController {
    private final BinaryContentService service;

    @GetMapping
    public List<BinaryContentDto> findAllByIdIn(@RequestParam List<UUID> binaryContentIds) {
        return service.findAllByIdIn(binaryContentIds);
    }

    @GetMapping("/{binaryContentId}")
    public BinaryContentDto find(@PathVariable UUID binaryContentId) {
        return service.find(binaryContentId);
    }

    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<? extends Resource> download(@PathVariable UUID binaryContentId) {
        return service.download(binaryContentId);
    }
}
