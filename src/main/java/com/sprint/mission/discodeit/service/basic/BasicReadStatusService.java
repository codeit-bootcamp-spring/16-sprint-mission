package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusAlreadyExistsException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.attribute.UserPrincipalNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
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
            throw new UserPrincipalNotFoundException(userId, channelId);
        }

        if (exists) {
            throw new ReadStatusAlreadyExistsException(userId, channelId);
        }

        ReadStatus readStatus = new ReadStatus(
                user,
                channel,
                dto.lastReadAt()
        );

        ReadStatus savedReadStatus =
                readStatusRepository.save(readStatus);

        ReadStatusDto readStatusDto =
                readStatusMapper.readStatusToReadStatusDto(savedReadStatus);

        log.info("읽음 상태 생성 성공 - readStatusId={}, userId={}, channelId={}",
                readStatusDto.id(), userId, channelId);

        return readStatusDto;
    }

    @Override
    @Transactional(readOnly = true)
    public ReadStatusDto findReadStatus(UUID readStatusId) {
        ReadStatus readStatus = findReadStatusEntity(readStatusId);

        ReadStatusDto readStatusDto =
                readStatusMapper.readStatusToReadStatusDto(readStatus);

        log.info("읽음 상태 조회 성공 - readStatusId={}", readStatusDto.id());

        return readStatusDto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadStatusDto> findAllReadStatusesByUserId(
            UUID userId
    ) {
        findUserEntity(userId);

        List<ReadStatusDto> readStatusDtos =
                readStatusMapper.readStatusesToReadStatusDtos(
                        readStatusRepository.findByUserId(userId)
                );

        log.info("사용자 읽음 상태 목록 조회 성공 - userId={}, count={}",
                userId, readStatusDtos.size());

        return readStatusDtos;
    }

    @Override
    @Transactional
    public ReadStatusDto updateReadStatus(
            UUID readStatusId,
            ReadStatusUpdateRequest dto
    ) {
        ReadStatus readStatus = findReadStatusEntity(readStatusId);

        readStatus.updateLastReadAt(dto.newLastReadAt());

        ReadStatusDto readStatusDto =
                readStatusMapper.readStatusToReadStatusDto(readStatus);

        log.info("읽음 상태 수정 성공 - readStatusId={}", readStatusDto.id());

        return readStatusDto;
    }

    @Override
    @Transactional
    public void deleteReadStatus(UUID readStatusId) {
        ReadStatus readStatus = findReadStatusEntity(readStatusId);

        readStatusRepository.delete(readStatus);

        log.info("읽음 상태 삭제 성공 - readStatusId={}", readStatusId);
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private Channel findChannelEntity(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() -> new ChannelNotFoundException(channelId));
    }

    private ReadStatus findReadStatusEntity(UUID readStatusId) {
        return readStatusRepository.findById(readStatusId)
                .orElseThrow(() -> new ReadStatusNotFoundException(readStatusId));
    }
}
