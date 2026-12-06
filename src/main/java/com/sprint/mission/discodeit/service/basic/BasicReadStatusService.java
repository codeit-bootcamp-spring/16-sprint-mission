package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readStatus.*;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;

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

        User user = this.userRepository.findById(userId)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태를 생성에 대한 사용자가 존재하지 않습니다."));
        Channel channel = this.channelRepository.findById(channelId)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태 생성에 대한 채널이 존재하지 않습니다."));

        if (this.readStatusRepository.findByChannelIdAndUserId(channelId, userId).isPresent()) {
            throw new IllegalArgumentException("이미 메세지 읽음 상태가 존재합니다.");
        }

        ReadStatus readStatus = new ReadStatus(user, channel);
        this.readStatusRepository.save(readStatus);
        return readStatusMapper.toDto(readStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public ReadStatusDto findById(UUID id) {
        ReadStatus readStatus = this.readStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태가 존재하지 않습니다."));
        return readStatusMapper.toDto(readStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ReadStatusDto> findAllByUserId(ReadStatusFindAllRequest findRequest, Pageable pageable) {
        UUID userId = findRequest.userId();
        Instant cursor = findRequest.cursor() != null ? findRequest.cursor() : Instant.now();
        Slice<ReadStatus> slice = this.readStatusRepository.findAllByUserIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                userId,
                cursor,
                pageable);

        return pageableMapper.toPageResponse(slice, BaseEntity::getCreatedAt, readStatusMapper::toDto);
    }

    @Override
    public ReadStatusDto update(UUID id, ReadStatusUpdateRequest updateRequest) {
        Instant lastReadTime = updateRequest.newLastReadAt();

        ReadStatus readStatus = this.readStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태가 존재하지 않습니다."));
        readStatus.update(lastReadTime);
        return readStatusMapper.toDto(readStatus);
    }

    @Override
    public void delete(UUID id) {
        ReadStatus readStatus = this.readStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태가 존재하지 않습니다."));
        this.readStatusRepository.delete(readStatus);
    }
}
