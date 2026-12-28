package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicReadStatusService implements ReadStatusService {
    private final ReadStatusRepository readStatusRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusMapper readStatusMapper;

    @Override
    @Transactional
    public ReadStatusDto.Response create(ReadStatusDto.Request request) {
        log.debug("읽음 상태 생성 시작: userId={}, channelId={}", request.getUserId(), request.getChannelId());
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException(Map.of("userId", request.getUserId())));
        Channel channel = channelRepository.findById(request.getChannelId())
                .orElseThrow(() -> new ChannelNotFoundException(Map.of("channelId", request.getChannelId())));

        if (readStatusRepository.existsByUserIdAndChannelId(user.getId(), channel.getId())) {
            throw new ReadStatusAlreadyExistsException(Map.of("userId", user.getId(),
                    "channelId", channel.getId()));
        }

        ReadStatus readStatus = new ReadStatus();
        readStatus.setUser(user);
        readStatus.setChannel(channel);
        readStatus.update(request.getLastReadAt()); // null이면 기본값(생성 시각) 유지
        ReadStatus savedStatus = readStatusRepository.save(readStatus);
        log.info("읽음 상태 생성 완료: readStatusId={}, userId={}, channelId={}", savedStatus.getId(), user.getId(), channel.getId());
        return readStatusMapper.toDto(savedStatus);
    }

    @Override
    @Transactional(readOnly = true)
    public ReadStatus find(UUID statusId) {
        ReadStatus readStatus = readStatusRepository.findById(statusId)
                .orElseThrow(() -> new ReadStatusNotFoundException(Map.of("statusId", statusId)));
        log.debug("읽음 상태 조회 완료: readStatusId={}", statusId);
        return readStatus;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReadStatusDto.Response> findAllByUserId(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(Map.of("userId", userId));
        }
        List<ReadStatus> readStatuses = readStatusRepository.findAllByUserId(userId);
        log.debug("유저별 읽음 상태 조회 완료: userId={}, readStatusCount={}", userId, readStatuses.size());
        return readStatusMapper.toDtoList(readStatuses);
    }

    @Override
    @Transactional
    public ReadStatusDto.Response update(UUID readStatusId, ReadStatusDto.UpdateReq request) {
        ReadStatus readStatus = readStatusRepository.findById(readStatusId)
                .orElseThrow(() -> new ReadStatusNotFoundException(Map.of("statusId", readStatusId)));

        readStatus.update(request.getNewLastReadAt());
        ReadStatus updatedStatus = readStatusRepository.save(readStatus);
        log.debug("읽음 상태 업데이트 완료: readStatusId={}", readStatusId); // 채널을 읽을 때마다 호출되므로 INFO로 남기지 않음
        return readStatusMapper.toDto(updatedStatus);
    }

    @Override
    @Transactional
    public void delete(UUID statusId) {
        log.debug("읽음 상태 삭제 시작: readStatusId={}", statusId);
        if (!readStatusRepository.existsById(statusId)) {
            throw new ReadStatusNotFoundException(Map.of("statusId", statusId));
        }

        readStatusRepository.deleteById(statusId);
        log.info("읽음 상태 삭제 완료: readStatusId={}", statusId);
    }
}
