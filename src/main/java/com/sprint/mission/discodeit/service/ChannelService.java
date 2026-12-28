package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.ChannelDto;
import com.sprint.mission.discodeit.entity.Channel;

import java.util.List;
import java.util.UUID;

public interface ChannelService {
    ChannelDto.Response createPublicChannel(ChannelDto.PublicCreateRequest request);
    ChannelDto.Response createPrivateChannel(List<UUID> participantIds);
    Channel find(UUID channelId);
    List<ChannelDto.Response> findAllByUserId(UUID userId);
    ChannelDto.Response update(UUID channelId, ChannelDto.UpdateRequest request);
    void delete(UUID channelId);
}
