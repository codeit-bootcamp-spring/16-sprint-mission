package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.BinaryContentDownloadApi;
import com.sprint.mission.discodeit.dto.response.BinaryContentMetadataResponse;
import com.sprint.mission.discodeit.service.BinaryContentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/binaryContents")
@RequiredArgsConstructor
public class BinaryContentDownloadController implements BinaryContentDownloadApi {

    private final BinaryContentService binaryContentService;

    @Override
    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<?> download(@PathVariable("binaryContentId") UUID binaryContentId) {
        return binaryContentService.download(binaryContentId);
    }

    @Override
    @GetMapping("/{binaryContentId}/metadata")
    public BinaryContentMetadataResponse metadata(@PathVariable("binaryContentId") UUID binaryContentId) {
        return BinaryContentMetadataResponse.from(binaryContentService.findMetadataById(binaryContentId));
    }

    @Override
    @GetMapping("/metadata")
    public List<BinaryContentMetadataResponse> metadataList(
            @RequestParam("binaryContentIds") List<UUID> binaryContentIds
    ) {
        return binaryContentService.findAllMetadataByIdIn(binaryContentIds).stream()
                .map(BinaryContentMetadataResponse::from)
                .toList();
    }
}
