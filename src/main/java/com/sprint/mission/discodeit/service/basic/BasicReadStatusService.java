package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.ReadStatusCreateRequest;
import com.sprint.mission.discodeit.dto.request.ReadStatusUpdateRequest;
import com.sprint.mission.discodeit.dto.response.ReadStatusDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.DuplicateReadStatusException;
import com.sprint.mission.discodeit.exception.ReadStatusNotFoundException;
import com.sprint.mission.discodeit.exception.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ReadStatusMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ReadStatusService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicReadStatusService implements ReadStatusService {
  private final ReadStatusRepository readStatusRepository;
  private final UserRepository userRepository;
  private final ChannelRepository channelRepository;
  private final ReadStatusMapper readStatusMapper;

  @Transactional
  @Override
  public ReadStatusDto create(ReadStatusCreateRequest request) {
    User user =
        userRepository
            .findById(request.userId())
            .orElseThrow(() -> new UserNotFoundException("존재하지 않는 사용자입니다."));
    Channel channel =
        channelRepository
            .findById(request.channelId())
            .orElseThrow(() -> new ChannelNotFoundException("존재하지 않는 채널입니다."));

    if (readStatusRepository.existsByUserIdAndChannelId(request.userId(), request.channelId()))
      throw new DuplicateReadStatusException("이미 존재하는 읽음 상태입니다.");

    Instant lastReadAt = request.lastReadAt() != null ? request.lastReadAt() : Instant.now();

    ReadStatus readStatus = readStatusRepository.save(new ReadStatus(user, channel, lastReadAt));

    return readStatusMapper.toDto(readStatus);
  }

  @Override
  public ReadStatusDto findById(UUID id) {
    ReadStatus readStatus = getReadStatusOrThrow(id);
    return readStatusMapper.toDto(readStatus);
  }

  @Override
  public List<ReadStatusDto> findAllByUserId(UUID userId) {
    return readStatusRepository.findAllByUserId(userId).stream()
        .map(readStatusMapper::toDto)
        .toList();
  }

  @Transactional
  @Override
  public ReadStatusDto update(UUID id, ReadStatusUpdateRequest request) {
    ReadStatus readStatus = getReadStatusOrThrow(id);

    Instant newLastReadAt =
        request.newLastReadAt() != null ? request.newLastReadAt() : Instant.now();
    readStatus.updateLastReadAt(newLastReadAt);

    return readStatusMapper.toDto(readStatus);
  }

  @Transactional
  @Override
  public void delete(UUID id) {
    readStatusRepository.delete(getReadStatusOrThrow(id));
  }

  private ReadStatus getReadStatusOrThrow(UUID id) {
    return readStatusRepository
        .findById(id)
        .orElseThrow(() -> new ReadStatusNotFoundException("존재하지 않는 읽음 상태입니다."));
  }
}
