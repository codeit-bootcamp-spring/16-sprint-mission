package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.ChannelApi;
import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.service.ChannelService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/channels")
public class ChannelController implements ChannelApi {

    private final ChannelService channelService;

    @Override
    @PostMapping("/public")
    public ResponseEntity<ChannelDto> createPublic(
            @Valid @RequestBody PublicChannelCreateRequest request
    ) {
        log.debug("공개 채널 생성 요청");

        ChannelDto channelDto = channelService.createPublicChannel(request);

        log.debug("공개 채널 생성 응답 - channelId={}", channelDto.id());

        return ResponseEntity.status(HttpStatus.CREATED).body(channelDto);
    }

    @Override
    @PostMapping("/private")
    public ResponseEntity<ChannelDto> createPrivate(
            @Valid @RequestBody PrivateChannelCreateRequest request
    ) {
        log.debug("비공개 채널 생성 요청");

        ChannelDto channelDto = channelService.createPrivateChannel(request);

        log.debug("비공개 채널 생성 응답 - channelId={}", channelDto.id());

        return ResponseEntity.status(HttpStatus.CREATED).body(channelDto);
    }

    @Override
    @GetMapping
    public ResponseEntity<List<ChannelDto>> findAccessible(
            @RequestParam UUID userId
    ) {
        log.debug("접근 가능 채널 목록 조회 요청 - userId={}", userId);

        List<ChannelDto> channelDtos =
                channelService.findAccessibleChannelsByUserId(userId);

        log.debug("접근 가능 채널 목록 조회 응답 - channelId={}, count={}",
                channelDtos.stream().map(ChannelDto::id).toList(),
                channelDtos.size());

        return ResponseEntity.ok(channelDtos);
    }

    @Override
    @PatchMapping("/{channelId}")
    public ResponseEntity<ChannelDto> update(
            @PathVariable UUID channelId,
            @RequestBody PublicChannelUpdateRequest request
    ) {
        log.debug("채널 수정 요청 - channelId={}", channelId);

        ChannelDto channelDto =
                channelService.updateChannel(channelId, request);

        log.debug("채널 수정 응답 - channelId={}", channelDto.id());

        return ResponseEntity.ok(channelDto);
    }

    @Override
    @DeleteMapping("/{channelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID channelId
    ) {
        log.debug("채널 삭제 요청 - channelId={}", channelId);

        channelService.deleteChannel(channelId);

        log.debug("채널 삭제 응답 - channelId={}", channelId);
    }
}
