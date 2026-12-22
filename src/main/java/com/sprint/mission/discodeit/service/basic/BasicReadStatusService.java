package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class BasicReadStatusService implements ReadStatusService {

    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper readStatusMapper;

    @Override
    @Transactional
    public ReadStatusDto createReadStatus(
            ReadStatusCreateRequest dto
    ) {
        UUID userId = dto.userId();
        UUID channelId = dto.channelId();

        User user = findUserEntity(userId);
        Channel channel = findChannelEntity(channelId);

        boolean exists = readStatusRepository
                .findByUserIdAndChannelId(userId, channelId)
                .isPresent();

        if (channel.getType() == ChannelType.PRIVATE && !exists) {
            throw new BusinessLogicException(
                    ExceptionCode.USER_NOT_PARTICIPANT
            );
        }

        if (exists) {
            throw new BusinessLogicException(
                    ExceptionCode.READ_STATUS_ALREADY_EXISTS
            );
        }

        ReadStatus readStatus = new ReadStatus(
                user,
                channel,
                dto.lastReadAt()
        );

        ReadStatus savedReadStatus =
                readStatusRepository.save(readStatus);

        return readStatusMapper.readStatusToReadStatusDto(savedReadStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public ReadStatusDto findReadStatus(UUID readStatusId) {
        ReadStatus readStatus = findReadStatusEntity(readStatusId);

        return readStatusMapper.readStatusToReadStatusDto(readStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadStatusDto> findAllReadStatusesByUserId(
            UUID userId
    ) {
        findUserEntity(userId);

        return readStatusMapper.readStatusesToReadStatusDtos(
                readStatusRepository.findByUserId(userId)
        );
    }

    @Override
    @Transactional
    public ReadStatusDto updateReadStatus(
            UUID readStatusId,
            ReadStatusUpdateRequest dto
    ) {
        ReadStatus readStatus = findReadStatusEntity(readStatusId);

        readStatus.updateLastReadAt(dto.newLastReadAt());

        return readStatusMapper.readStatusToReadStatusDto(readStatus);
    }

    @Override
    @Transactional
    public void deleteReadStatus(UUID readStatusId) {
        ReadStatus readStatus = findReadStatusEntity(readStatusId);

        readStatusRepository.delete(readStatus);
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.USER_NOT_FOUND,
                                userId
                        ));
    }

    private Channel findChannelEntity(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.CHANNEL_NOT_FOUND,
                                channelId
                        ));
    }

    private ReadStatus findReadStatusEntity(UUID readStatusId) {
        return readStatusRepository.findById(readStatusId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.READ_STATUS_NOT_FOUND
                        ));
    }
}
