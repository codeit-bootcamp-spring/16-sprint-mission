package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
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

  @Override
  @Transactional
  public ChannelDto create(PublicChannelCreateRequest request) {
    Channel channel = new Channel(
            ChannelType.PUBLIC, request.name(), request.description());

    Channel savedChannel = channelRepository.save(channel);
    return channelMapper.toDto(savedChannel, List.of(), null);
  }

  @Override
  @Transactional
  public ChannelDto create(PrivateChannelCreateRequest request) {
    List<User> participants = request.participantIds().stream()
            .distinct()
            .map(userId -> userRepository.findById(userId)
                    .orElseThrow(() -> new NoSuchElementException(
                            "User with id " + userId + " not found")))
            .toList();

    Channel savedChannel = channelRepository.save(
            new Channel(ChannelType.PRIVATE, null, null));

    participants.stream()
            .map(user -> new ReadStatus(user, savedChannel, savedChannel.getCreatedAt()))
            .forEach(readStatusRepository::save);

    return channelMapper.toDto(savedChannel, participants, null);
  }

  @Override
  public ChannelDto find(UUID channelId) {
    return toDto(findChannelOrThrow(channelId));
  }

  @Override
  public List<ChannelDto> findAllByUserId(UUID userId) {
    List<UUID> subscribedChannelIds = readStatusRepository.findAllByUserId(userId).stream()
            .map(readStatus -> readStatus.getChannel().getId())
            .toList();

    return channelRepository.findAll().stream()
            .filter(channel -> channel.getType() == ChannelType.PUBLIC
                    || subscribedChannelIds.contains(channel.getId()))
            .map(this::toDto)
            .toList();
  }

  @Override
  @Transactional
  public ChannelDto update(UUID channelId, PublicChannelUpdateRequest request) {
    Channel channel = findChannelOrThrow(channelId);

    if (channel.getType() == ChannelType.PRIVATE) {
      throw new IllegalArgumentException("Private channel cannot be updated");
    }

    channel.update(request.newName(), request.newDescription());
    return toDto(channel);
  }

  @Override
  @Transactional
  public void delete(UUID channelId) {
    Channel channel = findChannelOrThrow(channelId);

    messageRepository.deleteAllByChannelId(channelId);
    readStatusRepository.deleteAllByChannelId(channelId);
    channelRepository.delete(channel);
  }

  private Channel findChannelOrThrow(UUID channelId) {
    return channelRepository.findById(channelId)
            .orElseThrow(() -> new NoSuchElementException(
                    "Channel with id " + channelId + " not found"));
  }

  private ChannelDto toDto(Channel channel) {
    Instant lastMessageAt = messageRepository
            .findTopByChannel_IdOrderByCreatedAtDesc(channel.getId())
            .map(MessageRepository.LastMessageAt::getCreatedAt)
            .orElse(null);

    List<User> participants = List.of();
    if (channel.getType() == ChannelType.PRIVATE) {
      participants = readStatusRepository.findAllByChannelId(channel.getId()).stream()
              .map(ReadStatus::getUser)
              .toList();
    }

    return channelMapper.toDto(channel, participants, lastMessageAt);
  }
}