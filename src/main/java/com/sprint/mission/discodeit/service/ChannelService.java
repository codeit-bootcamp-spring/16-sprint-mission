package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.channel.FindAllChannelsRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface ChannelService {
    ChannelDto createPublic(PublicChannelCreateRequest createRequest);

    ChannelDto createPrivate(PrivateChannelCreateRequest createRequest);

    ChannelDto update(UUID id, PublicChannelUpdateRequest updateRequest);

    PageResponse<ChannelDto> findAllByUserId(FindAllChannelsRequest findRequest, Pageable pageable);

    void delete(UUID id);
}
