package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.annotation.swagger.binarycontent.BinaryContentDownloadDocs;
import com.sprint.mission.discodeit.annotation.swagger.binarycontent.BinaryContentListDocs;
import com.sprint.mission.discodeit.annotation.swagger.binarycontent.BinaryContentReadDocs;
import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.service.BinaryContentService;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/binaryContents")
@RequiredArgsConstructor
@Tag(name = "BinaryContent", description = "첨부 파일 API")
public class BinaryContentController {

    private final BinaryContentService binaryContentService;

    // ID에 해당하는 바이너리 콘텐츠를 단건 조회한다.
    @BinaryContentReadDocs
    @RequestMapping(value = "/{binaryContentId}", method = RequestMethod.GET)
    public ResponseEntity<BinaryContentDto> find(
            @PathVariable UUID binaryContentId) {

        BinaryContentDto response =
                binaryContentService.find(binaryContentId);

        return ResponseEntity.ok(response);
    }

    // 여러 ID에 해당하는 바이너리 콘텐츠 목록을 조회한다.
    @BinaryContentListDocs
    @RequestMapping(method = RequestMethod.GET)
    public List<BinaryContentDto> findAllByIdIn(
            @RequestParam("binaryContentIds") List<UUID> ids) {

        // Service에서 반환한 DTO 목록을 그대로 반환한다.
        return binaryContentService.findAllByIdIn(ids);
    }

    // ID에 해당하는 바이너리 콘텐츠를 다운로드한다.
    @BinaryContentDownloadDocs
    @GetMapping("/{binaryContentId}/download")
    public ResponseEntity<byte[]> download(
            @Parameter(
                    description = "다운로드할 파일 ID",
                    required = true
            )
            @PathVariable UUID binaryContentId) {

        BinaryContentDto binaryContent =
                binaryContentService.find(binaryContentId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        binaryContent.contentType()
                ))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(binaryContent.fileName(),
                                        StandardCharsets.UTF_8)
                                .build()
                                .toString()
                )
                .body(binaryContent.bytes());
    }
}