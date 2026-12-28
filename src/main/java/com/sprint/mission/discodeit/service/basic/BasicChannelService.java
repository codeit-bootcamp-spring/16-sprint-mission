package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.ChannelDto;
import com.sprint.mission.discodeit.dto.request.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.dto.request.PublicChannelUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.channel.PublicChannelNameDuplicateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.ChannelMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.ChannelService;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
public class BasicChannelService implements ChannelService {

  private final ChannelRepository channelRepository;
  //
  private final ReadStatusRepository readStatusRepository;
  private final MessageRepository messageRepository;
  private final UserRepository userRepository;
  private final ChannelMapper channelMapper;

  @Transactional
  @Override
  public ChannelDto create(PublicChannelCreateRequest request) {
    String name = request.name();
    String description = request.description();

    if(channelRepository.existsByChannelName(request.name())) {
      throw new PublicChannelNameDuplicateException(request.name());
    }

    log.info("Public 채널 생성 요청: name={}, description={}", name, description);
    Channel channel = new Channel(ChannelType.PUBLIC, name, description);

    channelRepository.save(channel);
    log.info("Public 채널 생성 완료: id={}, name={}, description={}",
            channel.getId(), channel.getName(), channel.getDescription());
    return channelMapper.toDto(channel);
  }

  @Transactional
  @Override
  public ChannelDto create(PrivateChannelCreateRequest request) {
    List<UUID> participantIds = request.participantIds().stream().distinct().toList();
    log.info("Private 채널 생성 요청: participantCount={}, participantIds={}",
            participantIds.size(), participantIds);

    List<User> users = userRepository.findAllById(participantIds);
    if (users.size() != participantIds.size()) {
      List<UUID> foundIds = users.stream().map(User::getId).toList();
      UUID missingId = participantIds.stream()
              .filter(id -> !foundIds.contains(id))
              .findFirst()
              .orElseThrow();
      log.warn("Private 채널 생성 실패 -> 존재하지 않는 사용자: userId={}", missingId);
      throw new UserNotFoundException(missingId);
    }

    Channel channel = new Channel(ChannelType.PRIVATE, null, null);
    channelRepository.save(channel);

    List<ReadStatus> readStatuses = users.stream()
            .map(user -> new ReadStatus(user, channel, channel.getCreatedAt()))
            .toList();
    readStatusRepository.saveAll(readStatuses);

    log.info("Private 채널 생성 완료: id={}, participantCount={}",
            channel.getId(), readStatuses.size());
    return channelMapper.toDto(channel);
  }

  @Transactional(readOnly = true)
  @Override
  public ChannelDto find(UUID channelId) {
    return channelRepository.findById(channelId)
        .map(channelMapper::toDto)
        .orElseThrow(
            () -> new ChannelNotFoundException(channelId));
  }

  @Transactional(readOnly = true)
  @Override
  public List<ChannelDto> findAllByUserId(UUID userId) {
    List<UUID> mySubscribedChannelIds = readStatusRepository.findAllByUserId(userId).stream()
        .map(ReadStatus::getChannel)
        .map(Channel::getId)
        .toList();

    return channelRepository.findAllByTypeOrIdIn(ChannelType.PUBLIC, mySubscribedChannelIds)
        .stream()
        .map(channelMapper::toDto)
        .toList();
  }

  @Transactional
  @Override
  public ChannelDto update(UUID channelId, PublicChannelUpdateRequest request) {
    String newName = request.newName();
    String newDescription = request.newDescription();
    log.info("채널 수정 요청: channelId={}, newName={}, newDescription={}",
            channelId, request.newName(), request.newDescription());
    Channel channel = channelRepository.findById(channelId)
        .orElseThrow(() -> {
              log.warn("채널 수정 실패 -> 존재하지 않는 채널 아이디: channelId={}", channelId);
              return new ChannelNotFoundException(channelId);
            });
    if (channel.getType().equals(ChannelType.PRIVATE)) {
      throw new PrivateChannelUpdateException(channelId);
    }
    if (newName != null && !newName.equals(channel.getName())
            && channelRepository.existsByChannelName(newName)) {
      log.warn("채널 수정 실패 -> 채널 이름 중복: channelId={}, newName={}", channelId, newName);
      throw new PublicChannelNameDuplicateException(newName);
    }
    channel.update(newName, newDescription);
    log.info("채널 수정 성공: channelId={}, name={}, description={}",
            channelId, channel.getName(), channel.getDescription());
    return channelMapper.toDto(channel);
  }

  @Transactional
  @Override
  public void delete(UUID channelId) {
    log.info("채널 삭제 요청: channelId={}", channelId);
    if (!channelRepository.existsById(channelId)) {
      log.warn("채널 삭제 실패 -> 존재하지 않는 채널 아이디: channelId={}", channelId);
      throw new ChannelNotFoundException(channelId);
    }

    messageRepository.deleteAllByChannelId(channelId);
    readStatusRepository.deleteAllByChannelId(channelId);

    channelRepository.deleteById(channelId);
    log.info("채널 삭제 완료: channelId={}", channelId);
  }
}
