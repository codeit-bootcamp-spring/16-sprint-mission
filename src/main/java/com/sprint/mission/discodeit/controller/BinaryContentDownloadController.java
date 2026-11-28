package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.BinaryContentDownloadApi;
import com.sprint.mission.discodeit.dto.BinaryContentDownload;
import com.sprint.mission.discodeit.dto.response.BinaryContentMetadataResponse;
import com.sprint.mission.discodeit.entity.BinaryContentMetadata;
import com.sprint.mission.discodeit.service.BinaryContentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import org.springframework.web.bind.annotation.RequestParam;
import java.util.List;
import java.util.UUID;
import java.util.Set;

@RestController
@RequestMapping("/api/binaryContents")
@RequiredArgsConstructor
public class BinaryContentDownloadController implements BinaryContentDownloadApi {

    private final BinaryContentService binaryContentService;

    @Override
    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<Resource> download(@PathVariable("binaryContentId") UUID binaryContentId) {
        BinaryContentDownload download = binaryContentService.download(binaryContentId);
        BinaryContentMetadata metadata = download.metadata();
        boolean previewImage = Set.of("image/png", "image/jpeg", "image/gif", "image/webp")
                .contains(metadata.contentType());
        ContentDisposition disposition = (previewImage
                ? ContentDisposition.inline() : ContentDisposition.attachment())
                .filename(metadata.fileName(), StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(metadata.contentType()))
                .contentLength(metadata.size())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(download.resource());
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
