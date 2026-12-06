package com.sprint.mission.discodeit.controller.api;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Tag(name = "Channel", description = "공개 및 비공개 채널 관리 API")
public interface ChannelApi {
    @PostMapping("/public")
    ResponseEntity<ChannelDto> createPublicChannel(@RequestBody PublicChannelCreateRequest request);

    @PostMapping("/private")
    ResponseEntity<ChannelDto> createPrivateChannel(@RequestBody PrivateChannelCreateRequest request);

    @GetMapping
    ResponseEntity<List<ChannelDto>> findAllByUserId(@RequestParam UUID userId);

    @PatchMapping("/{channelId}")
    ResponseEntity<ChannelDto> updateChannel(@PathVariable UUID channelId, @RequestBody PublicChannelUpdateRequest request);

    @DeleteMapping("/{channelId}")
    ResponseEntity<Void> deleteChannel(@PathVariable UUID channelId);
}