package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusFindAllRequest;
import com.sprint.mission.discodeit.dto.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.readstatus.DuplicateReadStatusException;
import com.sprint.mission.discodeit.exception.readstatus.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class BasicReadStatusService implements ReadStatusService {
    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper readStatusMapper;
    private final PageableMapper pageableMapper;

    @Override
    public ReadStatusDto create(ReadStatusCreateRequest createRequest) {
        UUID userId = createRequest.userId();
        UUID channelId = createRequest.channelId();

        log.debug("[ReadStatus] 채널 참여(읽음 상태 생성) 시작 - userId={}, channelId={}", userId, channelId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> UserNotFoundException.withId(userId));
        Channel channel = channelRepository.findById(channelId)
                .orElseThrow(() -> ChannelNotFoundException.withId(channelId));

        if (readStatusRepository.findByChannelIdAndUserId(channelId, userId).isPresent()) {
            throw DuplicateReadStatusException.of(userId, channelId);
        }

        ReadStatus readStatus = new ReadStatus(user, channel);
        ReadStatus savedReadStatus = readStatusRepository.save(readStatus);

        log.info("[ReadStatus] 채널 참여(읽음 상태 생성) 완료 - readStatusId={}, userId={}, channelId={}",
                savedReadStatus.getId(), userId, channelId);
        return readStatusMapper.toDto(savedReadStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public ReadStatusDto findById(UUID id) {
        log.debug("[ReadStatus] 단건 조회 요청 - readStatusId={}", id);

        ReadStatus readStatus = readStatusRepository.findById(id)
                .orElseThrow(() -> ReadStatusNotFoundException.withId(id));

        return readStatusMapper.toDto(readStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReadStatusDto> findAllByUserId(ReadStatusFindAllRequest findRequest, Pageable pageable) {
        UUID userId = findRequest.userId();
        Instant cursor = findRequest.cursor() != null ? findRequest.cursor() : Instant.now();

        log.debug("[ReadStatus] 사용자 읽음 상태 목록 조회 시작 - userId={}, cursor={}, pageSize={}",
                userId, cursor, pageable.getPageSize());

        Slice<ReadStatus> slice = readStatusRepository
                .findAllByUserIdAndCreatedAtLessThanOrderByCreatedAtDesc(userId, cursor, pageable);

        log.debug("[ReadStatus] 사용자 읽음 상태 목록 조회 완료 - userId={}, fetchedCount={}, hasNext={}",
                userId, slice.getNumberOfElements(), slice.hasNext());

        return pageableMapper.toPageResponse(slice, BaseEntity::getCreatedAt, readStatusMapper::toDto);
    }

    @Override
    public ReadStatusDto update(UUID id, ReadStatusUpdateRequest updateRequest) {
        Instant lastReadTime = updateRequest.newLastReadAt();
        log.debug("[ReadStatus] 마지막 읽음 시간 갱신 시작 - readStatusId={}, newLastReadAt={}", id, lastReadTime);

        ReadStatus readStatus = readStatusRepository.findById(id)
                .orElseThrow(() -> ReadStatusNotFoundException.withId(id));

        readStatus.update(lastReadTime);

        log.debug("[ReadStatus] 마지막 읽음 시간 갱신 완료 - readStatusId={}, lastReadAt={}", id, lastReadTime);
        return readStatusMapper.toDto(readStatus);
    }

    @Override
    public void delete(UUID id) {
        log.debug("[ReadStatus] 읽음 상태 삭제 시작 - readStatusId={}", id);

        ReadStatus readStatus = readStatusRepository.findById(id)
                .orElseThrow(() -> ReadStatusNotFoundException.withId(id));

        readStatusRepository.delete(readStatus);

        log.info("[ReadStatus] 읽음 상태 삭제 완료 - readStatusId={}, userId={}, channelId={}",
                id, readStatus.getUser().getId(), readStatus.getChannel().getId());
    }
}