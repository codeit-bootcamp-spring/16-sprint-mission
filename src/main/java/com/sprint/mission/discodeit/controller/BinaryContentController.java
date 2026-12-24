package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.annotation.swagger.binarycontent.BinaryContentDownloadDocs;
import com.sprint.mission.discodeit.annotation.swagger.binarycontent.BinaryContentListDocs;
import com.sprint.mission.discodeit.annotation.swagger.binarycontent.BinaryContentReadDocs;
import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/binaryContents")
@RequiredArgsConstructor
@Tag(name = "BinaryContent", description = "첨부 파일 API")
public class BinaryContentController {

    // 바이너리 콘텐츠의 메타 정보를 조회하기 위한 Service
    private final BinaryContentService binaryContentService;

    // 실제 바이너리 데이터의 다운로드를 담당하는 Storage
    private final BinaryContentStorage binaryContentStorage;

    // ID에 해당하는 바이너리 콘텐츠를 단건 조회한다.
    @BinaryContentReadDocs
    @RequestMapping(
            value = "/{binaryContentId}", method = RequestMethod.GET
    )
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

    // ID에 해당하는 바이너리 콘텐츠의 다운로드 처리를 Storage에 위임한다.
    @BinaryContentDownloadDocs
    @RequestMapping(
            value = "/{binaryContentId}/download", method = RequestMethod.GET
    )
    public ResponseEntity<?> download(
            @Parameter(
                    description = "다운로드할 파일 ID",
                    required = true
            )
            @PathVariable UUID binaryContentId) {

        log.debug("파일 다운로드 요청: binaryContentId={}", binaryContentId);
        // 1. 다운로드할 바이너리 콘텐츠의 메타 정보를 조회한다.
        BinaryContentDto binaryContent =
                binaryContentService.find(binaryContentId);

        // 2. 파일 다운로드 응답 생성 로직을 Storage에 위임한다.
        return binaryContentStorage.download(binaryContent);
    }
}
