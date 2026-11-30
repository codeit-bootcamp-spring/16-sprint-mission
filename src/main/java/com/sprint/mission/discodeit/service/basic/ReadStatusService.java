package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.dto.readStatus.*;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@RequiredArgsConstructor
@Service
@Transactional
public class ReadStatusService {
    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper mapper;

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
        return mapper.toDto(readStatus);
    }

    @Transactional(readOnly = true)
    public ReadStatusDto findById(UUID id) {
        ReadStatus readStatus = this.readStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태가 존재하지 않습니다."));
        return mapper.toDto(readStatus);
    }

    @Transactional(readOnly = true)
    public List<ReadStatusDto> findAllByUserId(UUID userId) {
        return this.readStatusRepository.findAllByUserId(userId)
                .stream()
                .map(mapper::toDto)
                .toList();
    }

    public ReadStatusDto update(UUID id, ReadStatusUpdateRequest updateRequest) {
        Instant lastReadTime = updateRequest.newLastReadAt();

        ReadStatus readStatus = this.readStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태가 존재하지 않습니다."));
        readStatus.update(lastReadTime);
        return mapper.toDto(readStatus);
    }

    public void delete(UUID id) {
        ReadStatus readStatus = this.readStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("메세지 읽음 상태가 존재하지 않습니다."));
        this.readStatusRepository.delete(readStatus);
    }
}
