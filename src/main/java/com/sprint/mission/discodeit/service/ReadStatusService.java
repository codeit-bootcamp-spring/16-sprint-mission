package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.request.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReadStatusService {
    private final ReadStatusRepository repository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper mapper;

    @Transactional(readOnly = true)
    public List<ReadStatusDto> findAllByUserId(UUID userId) {
        return repository.findAllByUser_Id(userId).stream().map(mapper::toDto).toList();
    }

    @Transactional
    public ReadStatusDto create(ReadStatusCreateRequest request) {
        if (request == null || request.userId() == null || request.channelId() == null) {
            throw new IllegalArgumentException("사용자 및 채널 ID가 필요합니다.");
        }
        if (repository.existsByUser_IdAndChannel_Id(request.userId(), request.channelId())) {
            throw new IllegalArgumentException("이미 읽음 상태가 존재합니다.");
        }
        User user = userRepository.findById(request.userId()).orElseThrow(() ->
                new ResourceNotFoundException("사용자를 찾을 수 없습니다."));
        Channel channel = channelRepository.findById(request.channelId()).orElseThrow(() ->
                new ResourceNotFoundException("채널을 찾을 수 없습니다."));
        Instant lastReadAt = request.lastReadAt() == null ? Instant.now() : request.lastReadAt();
        return mapper.toDto(repository.save(new ReadStatus(user, channel, lastReadAt)));
    }

    @Transactional
    public ReadStatusDto update(UUID id, ReadStatusUpdateRequest request) {
        if (request == null || request.newLastReadAt() == null) {
            throw new IllegalArgumentException("읽음 시간이 필요합니다.");
        }
        ReadStatus status = repository.findById(id).orElseThrow(() ->
                new ResourceNotFoundException("읽음 상태를 찾을 수 없습니다."));
        status.update(request.newLastReadAt());
        return mapper.toDto(status);
    }
}
