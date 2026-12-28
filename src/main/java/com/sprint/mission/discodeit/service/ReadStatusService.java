
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusAlreadyExistException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReadStatusService {

    private final ReadStatusRepository repository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper mapper;

    @Transactional(readOnly = true)
    public List<ReadStatusDto> findAllByUserId(UUID userId) {
        log.debug("읽음 상태 목록 조회: userId={}", userId);

        if (userId == null) {
            throw new InvalidRequestException("userId", null);
        }

        return repository.findAllByUser_Id(userId)
            .stream()
            .map(mapper::toDto)
            .toList();
    }

    @Transactional
    public ReadStatusDto create(ReadStatusCreateRequest request) {
        log.debug("읽음 상태 생성 시작");

        if (request == null
            || request.userId() == null
            || request.channelId() == null) {
            throw new InvalidRequestException(
                "readStatusCreateRequest",
                "missing userId or channelId"
            );
        }

        if (repository.existsByUser_IdAndChannel_Id(
            request.userId(),
            request.channelId()
        )) {
            throw new ReadStatusAlreadyExistException(
                request.userId(),
                request.channelId()
            );
        }

        User user = userRepository.findById(request.userId())
            .orElseThrow(() ->
                new UserNotFoundException(request.userId())
            );

        Channel channel = channelRepository.findById(request.channelId())
            .orElseThrow(() ->
                new ChannelNotFoundException(request.channelId())
            );

        Instant lastReadAt = request.lastReadAt() == null
            ? Instant.now()
            : request.lastReadAt();

        ReadStatus savedStatus = repository.save(
            new ReadStatus(user, channel, lastReadAt)
        );

        log.info(
            "읽음 상태 생성 완료: readStatusId={}",
            savedStatus.getId()
        );

        return mapper.toDto(savedStatus);
    }

    @Transactional
    public ReadStatusDto update(
        UUID readStatusId,
        ReadStatusUpdateRequest request
    ) {
        log.debug(
            "읽음 상태 수정 시작: readStatusId={}",
            readStatusId
        );

        if (request == null || request.newLastReadAt() == null) {
            throw new InvalidRequestException(
                "newLastReadAt",
                null
            );
        }

        if (readStatusId == null) {
            throw new InvalidRequestException("readStatusId", null);
        }

        ReadStatus status = repository.findById(readStatusId)
            .orElseThrow(() ->
                new ReadStatusNotFoundException(readStatusId)
            );

        status.update(request.newLastReadAt());

        log.info(
            "읽음 상태 수정 완료: readStatusId={}",
            readStatusId
        );

        return mapper.toDto(status);
    }
}
