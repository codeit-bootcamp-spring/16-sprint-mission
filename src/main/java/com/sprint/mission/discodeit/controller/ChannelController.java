package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.dto.request.PrivateChannelBody;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateBody;
import com.sprint.mission.discodeit.dto.response.ChannelListResponse;
import com.sprint.mission.discodeit.dto.response.ChannelResponse;
import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.controller.api.ChannelApi;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/channels")
@RequiredArgsConstructor
@Slf4j
public class ChannelController implements ChannelApi {
    private final ChannelService channelService;

    @PostMapping(value = "/public", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Override
    public ResponseEntity<ChannelResponse> createChannel(
            @Valid @RequestBody PublicChannelCreateRequest request
    ) {
        ChannelDto result = channelService.createPublic(request);

        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/channels/{id}")
                .buildAndExpand(result.id())
                .toUri();

        log.info("채널 생성 완료 channelId={} channelType={}", result.id(), result.type());
        return ResponseEntity.created(location)
                .body(new ChannelResponse(result));
    }

    @PostMapping(value = "/private", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Override
    public ResponseEntity<ChannelResponse> createPrivate(
            @Valid @RequestBody PrivateChannelBody request
    ) {
        ChannelDto result = channelService.createPrivate(new PrivateChannelCreateRequest(request.participantIds()));

        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/channels/{id}")
                .buildAndExpand(result.id())
                .toUri();

        log.info("채널 생성 완료 channelId={} channelType={}", result.id(), result.type());
        return ResponseEntity.created(location)
                .body(new ChannelResponse(result));
    }

    @PatchMapping(value = "/{channelId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Override
    public ResponseEntity<ChannelResponse> update(
            @PathVariable("channelId") UUID channelId,
            @Valid @RequestBody PublicChannelUpdateBody request
    ) {
        ChannelUpdateRequest serviceRequest = new ChannelUpdateRequest(
                channelId,
                request.newName(),
                request.newDescription()
        );
        channelService.update(serviceRequest);

        ChannelDto result = channelService.findById(channelId);

        log.info("채널 수정 완료 channelId={}", channelId);
        return ResponseEntity.ok(new ChannelResponse(result));
    }

    @DeleteMapping(value = "/{channelId}")
    @Override
    public ResponseEntity<Void> delete(
            @PathVariable("channelId") UUID channelId
    ) {
        channelService.delete(channelId);
        log.info("채널 삭제 완료 channelId={}", channelId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Override
    public ResponseEntity<List<ChannelListResponse>> findAllByUserId(
            @RequestParam("userId") UUID userId
    ) {
        List<ChannelListResponse> channels = channelService.findAllByUserId(userId).stream()
                .map(ChannelListResponse::new)
                .toList();

        return ResponseEntity.ok(channels);
    }

}
