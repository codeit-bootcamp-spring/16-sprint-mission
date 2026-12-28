package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.dto.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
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

@Service
@Transactional
@RequiredArgsConstructor
public class BasicReadStatusService implements ReadStatusService {

    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper readStatusMapper;

    @Override
    public ReadStatusDto create(ReadStatusCreateRequest request) {
        if (request == null) {
            throw new InvalidInputException("읽음 상태 생성 요청은 null일 수 없습니다.");
        }
        if (request.userId() == null || request.channelId() == null || request.lastReadAt() == null) {
            throw new InvalidInputException("사용자, 채널, 마지막 읽은 시각은 필수입니다.");
        }

        User user = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "사용자를 찾을 수 없습니다: " + request.userId()));
        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "채널을 찾을 수 없습니다: " + request.channelId()));

        if (readStatusRepository.findByUser_IdAndChannel_Id(
                request.userId(), request.channelId()).isPresent()) {
            throw new InvalidInputException("해당 사용자의 채널 읽음 상태가 이미 존재합니다.");
        }

        ReadStatus readStatus = new ReadStatus(
                user, channel, request.lastReadAt()
        );
        return readStatusMapper.toDto(readStatusRepository.save(readStatus));
    }

    private ReadStatus findById(UUID id) {
        return readStatusRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "읽음 상태를 찾을 수 없습니다: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadStatusDto> findAllByUserId(UUID userId) {
        return readStatusRepository.findAllByUser_Id(userId).stream()
                .map(readStatusMapper::toDto)
                .toList();
    }

    @Override
    public ReadStatusDto update(ReadStatusUpdateRequest request) {
        if (request == null) {
            throw new InvalidInputException("읽음 상태 수정 요청은 null일 수 없습니다.");
        }
        if (request.id() == null || request.lastReadAt() == null) {
            throw new InvalidInputException("읽음 상태 ID와 마지막 읽은 시각은 필수입니다.");
        }

        ReadStatus readStatus = findById(request.id());
        readStatus.updateLastReadAt(request.lastReadAt());
        readStatusRepository.flush();
        return readStatusMapper.toDto(readStatus);

    }

    @Override
    public void delete(UUID id) {
        readStatusRepository.delete(findById(id));
    }
}
