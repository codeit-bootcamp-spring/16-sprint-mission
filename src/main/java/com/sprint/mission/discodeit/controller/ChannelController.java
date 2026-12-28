package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.service.ChannelService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/channels")
public class ChannelController {

    private final ChannelService service;

    @GetMapping
    public List<ChannelDto> findAll(@RequestParam UUID userId) {
        log.debug("채널 목록 조회 요청: userId={}", userId);
        return service.findAll(userId);
    }

    @PostMapping("/public")
    public ResponseEntity<ChannelDto> createPublic(
        @Valid @RequestBody PublicChannelCreateRequest request
    ) {
        log.debug("공개 채널 생성 요청");

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.createPublic(request));
    }

    @PostMapping("/private")
    public ResponseEntity<ChannelDto> createPrivate(
        @Valid @RequestBody PrivateChannelCreateRequest request
    ) {
        log.debug("비공개 채널 생성 요청");

        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.createPrivate(request));
    }

    @PatchMapping("/{channelId}")
    public ChannelDto update(
        @PathVariable UUID channelId,
        @Valid @RequestBody PublicChannelUpdateRequest request
    ) {
        log.debug("채널 수정 요청: channelId={}", channelId);
        return service.update(channelId, request);
    }

    @DeleteMapping("/{channelId}")
    public ResponseEntity<Void> delete(@PathVariable UUID channelId) {
        log.debug("채널 삭제 요청: channelId={}", channelId);
        service.delete(channelId);
        return ResponseEntity.noContent().build();
    }
}