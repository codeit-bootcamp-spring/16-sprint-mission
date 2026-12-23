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
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import com.sprint.mission.discodeit.service.DataCleanupService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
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

        ChannelDto channelDto =
                channelMapper.channelToChannelDto(savedChannel);

        log.info("공개 채널 생성 성공 - channelId={}", channelDto.id());

        return channelDto;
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

        ChannelDto channelDto =
                channelMapper.channelToChannelDto(savedChannel);

        if (dto.participantIds() != null) {
            for (UUID participantId : dto.participantIds()) {
                User user = findUserEntity(participantId);
                createReadStatusIfAbsent(user, savedChannel);
            }
        }

        log.info("비공개 채널 생성 성공 - channelId={}, requestedParticipantCount={}",
                channelDto.id(),
                dto.participantIds() == null ? 0 : dto.participantIds().size());

        return channelDto;
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto joinChannel(UUID channelId, UUID userId) {
        findUserEntity(userId);
        Channel channel = findChannelEntity(channelId);

        if (channel.getType() == ChannelType.PRIVATE) {
            throw new BusinessLogicException(
                    ExceptionCode.PRIVATE_CHANNEL_CANNOT_BE_JOINED,
                    Map.of("userId", userId, "channelId", channelId)
            );
        }

        ChannelDto channelDto =
                channelMapper.channelToChannelDto(channel);

        log.info("채널 참여 가능 확인 - userId={}, channelId={}",
                userId, channelId);

        return channelDto;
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

        log.info("채널 퇴장 처리 완료 - userId={}, channelId={}",
                userId, channelId);
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto findChannel(UUID channelId) {
        Channel channel = findChannelEntity(channelId);

        ChannelDto channelDto =
                channelMapper.channelToChannelDto(channel);

        log.info("채널 조회 성공 - channelId={}", channelDto.id());

        return channelDto;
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

        log.debug("접근 가능 채널 조회 상세 - userId={}, publicCount={}, privateCount={}",
                userId,
                publicChannels.size(),
                accessibleChannels.size() - publicChannels.size());

        List<ChannelDto> channelDtos =
                channelMapper.channelsToChannelDtos(accessibleChannels);

        log.info("접근 가능 채널 목록 조회 성공 - userId={}, count={}",
                userId, channelDtos.size());

        return channelDtos;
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
                    ExceptionCode.PRIVATE_CHANNEL_CANNOT_BE_UPDATED,
                    Map.of("channelId", channelId)
            );
        }

        if (dto.newName() != null) {
            channel.changeName(dto.newName());
        }

        if (dto.newDescription() != null) {
            channel.changeDescription(dto.newDescription());
        }

        ChannelDto channelDto =
                channelMapper.channelToChannelDto(channel);

        log.info("채널 수정 성공 - channelId={}", channelDto.id());

        return channelDto;
    }

    @Override
    @Transactional
    public void deleteChannel(UUID channelId) {
        dataCleanupService.deleteChannelData(channelId);

        log.info("채널 삭제 성공 - channelId={}", channelId);
    }

    private Channel findChannelEntity(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() -> new BusinessLogicException(
                        ExceptionCode.CHANNEL_NOT_FOUND,
                        Map.of("channelId", channelId),
                        channelId));
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessLogicException(
                        ExceptionCode.USER_NOT_FOUND,
                        Map.of("userId", userId),
                        userId));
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
