package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.docs.ChannelControllerDocs;
import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.channel.*;
import com.sprint.mission.discodeit.service.ChannelService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("api/channels")
public class ChannelController implements ChannelControllerDocs {
    private final ChannelService channelService;

    @RequestMapping(value = "/public", method = RequestMethod.POST)
    public ResponseEntity<ChannelDto> createPublicChannel(@Valid @RequestBody PublicChannelCreateRequest createRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.channelService.createPublic(createRequest));
    }

    @RequestMapping(value = "/private", method = RequestMethod.POST)
    public ResponseEntity<ChannelDto> createPrivateChannel(@Valid @RequestBody PrivateChannelCreateRequest createRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(this.channelService.createPrivate(createRequest));
    }

    @RequestMapping(value = "/{channelId}", method = RequestMethod.PATCH)
    public ResponseEntity<ChannelDto> updatePublicChannel(@NotNull @PathVariable UUID channelId,
                                                          @RequestBody PublicChannelUpdateRequest updateRequest) {
        return ResponseEntity.status(HttpStatus.OK).body(this.channelService.update(channelId, updateRequest));
    }

    @RequestMapping(method = RequestMethod.GET)
    public ResponseEntity<PageResponse<ChannelDto>> findAllChannels(@Valid @ModelAttribute FindAllChannelsRequest findRequest,
                                                                    @PageableDefault(
                                                                            size = 50,
                                                                            page = 0,
                                                                            sort = "createdAt",
                                                                            direction = Sort.Direction.DESC
                                                                    ) Pageable pageable) {
        return ResponseEntity.status(HttpStatus.OK).body(this.channelService.findAllByUserId(findRequest, pageable));
    }

    @RequestMapping(value = "/{channelId}", method = RequestMethod.DELETE)
    public ResponseEntity<Void> deleteChannel(@NotNull @PathVariable UUID channelId) {
        this.channelService.delete(channelId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
