package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.ChannelApi;
import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.PrivateChannelRequest;
import com.sprint.mission.discodeit.dto.PublicChannelRequest;
import com.sprint.mission.discodeit.entity.Channel;

import com.sprint.mission.discodeit.service.ChannelService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/channels")
public class ChannelController implements ChannelApi {
    private final ChannelService channelService;

    public ChannelController(ChannelService channelService) {
        this.channelService = channelService;
    }

    @Override
    @PostMapping("/public")
    public ResponseEntity<ChannelDto> createPublic(@RequestBody PublicChannelRequest request) {
        Channel channel = channelService.createPublic(request);
        ChannelDto response = channelService.findById(channel.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @Override
    @PostMapping("/private")
    public ResponseEntity<ChannelDto> createPrivate(@RequestBody PrivateChannelRequest request) {
        Channel channel = channelService.createPrivate(request);
        ChannelDto response = channelService.findById(channel.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }


    @Override
    @PatchMapping("/{channelId}")
    public ChannelDto update(@PathVariable UUID channelId, @RequestBody ChannelUpdateRequest request){
        ChannelUpdateRequest channelUpdateRequest = new ChannelUpdateRequest(channelId, request.newName(), request.newDescription());
        Channel channel = channelService.update(channelUpdateRequest);
        return channelService.findById(channel.getId());
    }

    @Override
    @DeleteMapping("/{channelId}")
    public ResponseEntity<Void> delete(@PathVariable UUID channelId){
        channelService.delete(channelId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @GetMapping
    public List<ChannelDto> findAllByUserId(@RequestParam("userId") UUID userId){
        return channelService.findAllByUserId(userId);
    }
}