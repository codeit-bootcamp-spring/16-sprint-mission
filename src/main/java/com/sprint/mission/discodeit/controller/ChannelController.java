package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.docs.ChannelControllerDocs;
import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.channel.FindAllChannelsRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.service.ChannelService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/channels")
public class ChannelController implements ChannelControllerDocs {
    private final ChannelService channelService;

    @PostMapping("/public")
    public ResponseEntity<ChannelDto> createPublicChannel(@Valid @RequestBody PublicChannelCreateRequest createRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(channelService.createPublic(createRequest));
    }

    @PostMapping("/private")
    public ResponseEntity<ChannelDto> createPrivateChannel(@Valid @RequestBody PrivateChannelCreateRequest createRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(channelService.createPrivate(createRequest));
    }

    @PatchMapping("/{channelId}")
    public ResponseEntity<ChannelDto> updatePublicChannel(@NotNull @PathVariable UUID channelId,
                                                          @Valid @RequestBody PublicChannelUpdateRequest updateRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(channelService.update(channelId, updateRequest));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ChannelDto>> findAllChannels(@Valid @ModelAttribute FindAllChannelsRequest findRequest,
                                                                    @PageableDefault(
                                                                            size = 50,
                                                                            page = 0,
                                                                            sort = "createdAt",
                                                                            direction = Sort.Direction.DESC
                                                                    ) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(channelService.findAllByUserId(findRequest, pageable));
    }

    @DeleteMapping("/{channelId}")
    public ResponseEntity<Void> deleteChannel(@NotNull @PathVariable UUID channelId) {
        channelService.delete(channelId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
