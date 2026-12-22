package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.ChannelApi;
import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.service.ChannelService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/channels")
public class ChannelController implements ChannelApi {

    private final ChannelService channelService;

    @Override
    @PostMapping("/public")
    @ResponseStatus(HttpStatus.CREATED)
    public ChannelDto createPublic(
            @Valid @RequestBody PublicChannelCreateRequest request
    ) {
        return channelService.createPublicChannel(request);
    }

    @Override
    @PostMapping("/private")
    @ResponseStatus(HttpStatus.CREATED)
    public ChannelDto createPrivate(
            @Valid @RequestBody PrivateChannelCreateRequest request
    ) {
        return channelService.createPrivateChannel(request);
    }

    @Override
    @GetMapping
    public List<ChannelDto> findAccessible(
            @RequestParam UUID userId
    ) {
        return channelService.findAccessibleChannelsByUserId(userId);
    }

    @Override
    @PatchMapping("/{channelId}")
    public ChannelDto update(
            @PathVariable UUID channelId,
            @RequestBody PublicChannelUpdateRequest request
    ) {
        return channelService.updateChannel(channelId, request);
    }

    @Override
    @DeleteMapping("/{channelId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID channelId
    ) {
        channelService.deleteChannel(channelId);
    }
}
