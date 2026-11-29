package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.BinaryContentApi;
import com.sprint.mission.discodeit.dto.response.BinaryContentResponse;
import com.sprint.mission.discodeit.service.BinaryContentService;
import lombok.RequiredArgsConstructor;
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
public class BinaryContentController implements BinaryContentApi {

    private final BinaryContentService binaryContentService;

    @Override
    @GetMapping("/{binaryContentId}")
    public BinaryContentResponse findById(@PathVariable("binaryContentId") UUID binaryContentId) {
        return new BinaryContentResponse(binaryContentService.findById(binaryContentId));
    }

    @Override
    @GetMapping
    public List<BinaryContentResponse> findAllByIdIn(
            @RequestParam("binaryContentIds") List<UUID> binaryContentIds
    ) {
        return binaryContentService.findAllByIdIn(binaryContentIds).stream()
                .map(BinaryContentResponse::new)
                .toList();
    }
}
