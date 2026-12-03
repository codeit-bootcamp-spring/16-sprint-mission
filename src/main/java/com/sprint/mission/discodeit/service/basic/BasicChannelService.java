package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.channel.ChannelDto;
import com.sprint.mission.discodeit.dto.channel.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.DataCleanupService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class BasicChannelService implements ChannelService {

    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final DataCleanupService dataCleanupService;
    private final ChannelMapper channelMapper;

    @Override
    @Transactional
    public ChannelDto createPublicChannel(
            PublicChannelCreateRequest dto
    ) {
        Channel channel = new Channel(
                ChannelType.PUBLIC,
                dto.name(),
                dto.description()
        );

        Channel savedChannel = channelRepository.save(channel);

        return channelMapper.channelToChannelDto(savedChannel);
    }

    @Override
    @Transactional
    public ChannelDto createPrivateChannel(
            PrivateChannelCreateRequest dto
    ) {
        Channel channel = new Channel(
                ChannelType.PRIVATE,
                null,
                null
        );

        Channel savedChannel = channelRepository.save(channel);

        if (dto.participantIds() != null) {
            for (UUID participantId : dto.participantIds()) {
                User user = findUserEntity(participantId);

                createReadStatusIfAbsent(user, savedChannel);
            }
        }

        return channelMapper.channelToChannelDto(savedChannel);
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto joinChannel(UUID channelId, UUID userId) {
        findUserEntity(userId);
        Channel channel = findChannelEntity(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new IllegalArgumentException(
                    "비공개 채널에는 임의로 참여할 수 없습니다."
            );
        }

        return channelMapper.channelToChannelDto(channel);
    }

    @Override
    @Transactional
    public void leaveChannel(UUID channelId, UUID userId) {
        findUserEntity(userId);
        Channel channel = findChannelEntity(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            readStatusRepository
                    .findByUserIdAndChannelId(userId, channelId)
                    .ifPresent(readStatusRepository::delete);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto findChannel(UUID channelId) {
        Channel channel = findChannelEntity(channelId);

        return channelMapper.channelToChannelDto(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> findAccessibleChannelsByUserId(UUID userId) {
        findUserEntity(userId);

        List<Channel> publicChannels =
                channelRepository.findByType(ChannelType.PUBLIC);

        List<Channel> accessibleChannels =
                new ArrayList<>(publicChannels);

        List<ReadStatus> readStatuses =
                readStatusRepository.findByUserId(userId);

        for (ReadStatus readStatus : readStatuses) {
            Channel channel = readStatus.getChannel();

            if (channel.getType() == ChannelType.PRIVATE) {
                accessibleChannels.add(channel);
            }
        }

        return channelMapper.channelsToChannelDtos(accessibleChannels);
    }

    @Override
    @Transactional
    public ChannelDto updateChannel(
            UUID channelId,
            PublicChannelUpdateRequest dto
    ) {
        Channel channel = findChannelEntity(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new BusinessLogicException(
                    ExceptionCode.PRIVATE_CHANNEL_CANNOT_BE_UPDATED
            );
        }

        if (dto.newName() != null) {
            channel.changeName(dto.newName());
        }

        if (dto.newDescription() != null) {
            channel.changeDescription(dto.newDescription());
        }

        return channelMapper.channelToChannelDto(channel);
    }

    @Override
    @Transactional
    public void deleteChannel(UUID channelId) {
        dataCleanupService.deleteChannelData(channelId);
    }

    private Channel findChannelEntity(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.CHANNEL_NOT_FOUND, channelId));
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(()
                        -> new BusinessLogicException(ExceptionCode.USER_NOT_FOUND, userId));
    }

    private void createReadStatusIfAbsent(
            User user,
            Channel channel
    ) {
        readStatusRepository
                .findByUserIdAndChannelId(user.getId(), channel.getId())
                .orElseGet(() -> {
                    ReadStatus readStatus =
                            new ReadStatus(user, channel, null);

                    return readStatusRepository.save(readStatus);
                });
    }
}
