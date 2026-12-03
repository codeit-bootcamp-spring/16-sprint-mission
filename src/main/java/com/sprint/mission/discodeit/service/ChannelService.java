package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;

import java.util.List;
import java.util.UUID;

public interface ChannelService {

    ChannelDto createPublicChannel(PublicChannelCreateRequest dto);

    ChannelDto createPrivateChannel(PrivateChannelCreateRequest dto);

    // 채널 입장
    ChannelDto joinChannel(UUID channelId, UUID userId);

    // 채널 퇴장
    void leaveChannel(UUID channelId, UUID userId);

    ChannelDto findChannel(UUID channelId);

    List<ChannelDto> findAccessibleChannelsByUserId(UUID userId);

    ChannelDto updateChannel(UUID channelId, PublicChannelUpdateRequest dto);

    void deleteChannel(UUID channelId);
}