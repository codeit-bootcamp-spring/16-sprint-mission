package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.*;

import java.util.List;
import java.util.UUID;

public interface ChannelService {
    ChannelDto createPublic(PublicChannelCreateRequest createRequest);

    ChannelDto createPrivate(PrivateChannelCreateRequest createRequest);

    ChannelDto update(UUID id, PublicChannelUpdateRequest updateRequest);

    List<ChannelDto> findAllByUserId(UUID userId);

    void delete(UUID id);
}
