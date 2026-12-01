package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.response.ChannelDto;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.exception.*;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.ChannelService;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicChannelService implements ChannelService {
  private final ChannelRepository channelRepository;
  private final UserRepository userRepository;
  private final ReadStatusRepository readStatusRepository;
  private final MessageRepository messageRepository;
  private final ChannelMapper channelMapper;

  @Transactional
  @Override
  public ChannelDto createPrivate(PrivateChannelCreateRequest request) {
    Set<UUID> memberIds = new LinkedHashSet<>(request.participantIds());

    List<User> members =
        memberIds.stream()
            .map(id ->
                userRepository
                    .findById(id)
                    .orElseThrow(() -> new UserNotFoundException("존재하지 않는 사용자입니다.")))
            .toList();

    Channel channel = new Channel(ChannelType.PRIVATE, null, null);
    members.forEach(
        member -> readStatusRepository.save(new ReadStatus(member, channel, Instant.now())));

    return channelMapper.toDto(channel);
  }

  @Transactional
  @Override
  public ChannelDto createPublic(PublicChannelCreateRequest request) {
    Channel channel = new Channel(ChannelType.PUBLIC, request.name(), request.description());
    channelRepository.save(channel);
    return channelMapper.toDto(channel);
  }

  @Override
  public ChannelDto findById(UUID id) {
    Channel channel = getChannelOrThrow(id);
    return channelMapper.toDto(channel);
  }

  private Channel getChannelOrThrow(UUID id) {
    return channelRepository
        .findById(id)
        .orElseThrow(() -> new ChannelNotFoundException("존재하지 않는 채널입니다."));
  }

  @Override
  public List<ChannelDto> findAll() {
    return channelRepository.findAll().stream().map(channelMapper::toDto).toList();
  }

  @Override
  public List<ChannelDto> findAllByUserId(UUID userId) {
    Set<UUID> joinedChannelIds =
            readStatusRepository.findAllByUserId(userId).stream()
                    .map(readStatus -> readStatus.getChannel().getId())
                    .collect(Collectors.toSet());

    return channelRepository.findAll().stream()
            .filter(channel ->
                    channel.getType() == ChannelType.PUBLIC || joinedChannelIds.contains(channel.getId()))
            .map(channelMapper::toDto)
            .toList();
  }

  @Transactional
  @Override
  public ChannelDto update(UUID id, ChannelUpdateRequest request) {
    Channel channel = getChannelOrThrow(id);
    if (channel.getType() == ChannelType.PRIVATE)
      throw new PrivateChannelUpdateNotAllowedException("PRIVATE 채널은 수정할 수 없습니다.");

    channel.update(request.newName(), request.newDescription());
    return channelMapper.toDto(channel);
  }

  @Transactional
  @Override
  public void delete(UUID id) {
    Channel channel = getChannelOrThrow(id);
    messageRepository.deleteAll(messageRepository.findAllByChannelId(id));
    channelRepository.delete(channel);
  }

  @Transactional
  @Override
  public void join(UUID id, UUID userId) {
    Channel channel = getChannelOrThrow(id);
    if (channel.getType() == ChannelType.PRIVATE)
      throw new PrivateChannelJoinNotAllowedException("PRIVATE 채널에는 참여할 수 없습니다.");

    User user =
        userRepository
            .findById(userId)
            .orElseThrow(() -> new UserNotFoundException("존재하지 않는 사용자입니다."));

    if (readStatusRepository.existsByUserIdAndChannelId(userId, id))
      throw new DuplicateReadStatusException("이미 참여한 채널입니다.");

    readStatusRepository.save(new ReadStatus(user, channel, Instant.now()));
  }

  @Transactional
  @Override
  public void leave(UUID id, UUID userId) {
    getChannelOrThrow(id);
    readStatusRepository
        .findByUserIdAndChannelId(userId, id)
        .ifPresent(readStatusRepository::delete);
  }
}
