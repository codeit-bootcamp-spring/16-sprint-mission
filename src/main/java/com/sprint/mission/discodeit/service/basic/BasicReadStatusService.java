package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.readstatus.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.readstatus.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.DuplicateResourceException;
import com.sprint.mission.discodeit.exception.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.UserNotFoundException;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BasicReadStatusService implements ReadStatusService {

    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;

    @Override
    public ReadStatusDto create(ReadStatusCreateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("읽음 상태 생성 정보는 필수입니다.");
        }

        if (request.userId() == null) {
            throw new IllegalArgumentException("사용자 ID는 필수입니다.");
        }

        if (request.channelId() == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        User user = userRepository.findById(request.userId())
                .orElseThrow(() ->
                        new UserNotFoundException("사용자를 찾을 수 없습니다.")
                );

        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() ->
                        new ChannelNotFoundException("채널을 찾을 수 없습니다.")
                );

        Optional<ReadStatus> existingStatus =
                readStatusRepository.findByUser_IdAndChannel_Id(
                        user.getId(),
                        channel.getId()
                );

        if (existingStatus.isPresent()) {
            throw new DuplicateResourceException(
                    "이미 해당 채널의 읽음 상태가 존재합니다."
            );
        }

        ReadStatus readStatus = new ReadStatus(user, channel);

        ReadStatus savedReadStatus = readStatusRepository.save(readStatus);

        return toDto(savedReadStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ReadStatusDto> findById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("읽음 상태 ID는 필수입니다.");
        }

        return readStatusRepository.findById(id)
                .map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadStatusDto> findAllByUserId(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("사용자 ID는 필수입니다.");
        }

        return readStatusRepository.findAllByUser_Id(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public ReadStatusDto update(
            UUID readStatusId,
            ReadStatusUpdateRequest request
    ) {
        if (readStatusId == null) {
            throw new IllegalArgumentException("읽음 상태 ID는 필수입니다.");
        }

        if (request == null) {
            throw new IllegalArgumentException("읽음 상태 수정 정보는 필수입니다.");
        }

        if (request.newLastReadAt() == null) {
            throw new IllegalArgumentException("마지막 읽음 시간은 필수입니다.");
        }

        ReadStatus readStatus = readStatusRepository.findById(readStatusId)
                .orElseThrow(() ->
                        new ReadStatusNotFoundException("읽음 상태를 찾을 수 없습니다.")
                );

        readStatus.updateLastReadAt(request.newLastReadAt());

        return toDto(readStatus);
    }

    @Override
    public void delete(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("읽음 상태 ID는 필수입니다.");
        }

        readStatusRepository.findById(id)
                .orElseThrow(() ->
                        new ReadStatusNotFoundException("읽음 상태를 찾을 수 없습니다.")
                );

        readStatusRepository.deleteById(id);
    }

    private ReadStatusDto toDto(ReadStatus readStatus) {
        return new ReadStatusDto(
                readStatus.getId(),
                readStatus.getCreatedAt(),
                readStatus.getUpdatedAt(),
                readStatus.getUser().getId(),
                readStatus.getChannel().getId(),
                readStatus.getLastReadAt()
        );
    }
}