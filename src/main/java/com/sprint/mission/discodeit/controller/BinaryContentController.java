package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.BinaryContentApi;
import com.sprint.mission.discodeit.dto.response.BinaryContentMetadataResponse;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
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

@RestController
@RequestMapping("/api/binaryContents")
@RequiredArgsConstructor
@Slf4j
public class BinaryContentController implements BinaryContentApi {

    private final BinaryContentService binaryContentService;
    private final BinaryContentMapper binaryContentMapper;
    private final BinaryContentStorage binaryContentStorage;

    @Override
    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<?> download(@PathVariable("binaryContentId") UUID binaryContentId) {
        var metadata = binaryContentService.findMetadataById(binaryContentId);
        var response = binaryContentStorage.download(binaryContentMapper.toDto(metadata));
        log.info("파일 다운로드 응답 준비 method=GET path=/api/binaryContents/{}/download sizeBytes={}", binaryContentId, metadata.size());
        return response;
    }

    @Override
    @GetMapping("/{binaryContentId}")
    public BinaryContentMetadataResponse findById(@PathVariable("binaryContentId") UUID binaryContentId) {
        return BinaryContentMetadataResponse.from(binaryContentService.findMetadataById(binaryContentId));
    }

    @Override
    @GetMapping
    public List<BinaryContentMetadataResponse> findAllByIdIn(
            @RequestParam("binaryContentIds") List<UUID> binaryContentIds
    ) {
        return binaryContentService.findAllMetadataByIdIn(binaryContentIds).stream()
                .map(BinaryContentMetadataResponse::from)
                .toList();
    }
}
