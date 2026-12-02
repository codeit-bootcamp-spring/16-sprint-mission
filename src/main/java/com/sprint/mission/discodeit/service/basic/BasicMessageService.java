package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.*;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.*;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicMessageService implements MessageService {
  private final UserRepository userRepository;
  private final ChannelRepository channelRepository;
  private final ReadStatusRepository readStatusRepository;
  private final MessageRepository messageRepository;
  private final BinaryContentRepository binaryContentRepository;
  private final BinaryContentStorage binaryContentStorage;
  private final MessageMapper messageMapper;
  private final PageResponseMapper pageResponseMapper;

  @Transactional
  @Override
  public MessageDto create(
      MessageCreateRequest request, List<BinaryContentCreateRequest> attachmentRequests) {
    Channel channel =
        channelRepository
            .findById(request.channelId())
            .orElseThrow(() -> new ChannelNotFoundException("존재하지 않는 채널입니다."));
    User author =
        userRepository
            .findById(request.authorId())
            .orElseThrow(() -> new UserNotFoundException("존재하지 않는 사용자입니다."));

    if (channel.getType() == ChannelType.PRIVATE
        && !readStatusRepository.existsByUserIdAndChannelId(request.authorId(), channel.getId())) {
      throw new ChannelMemberRequiredException("채널 멤버만 메시지를 작성할 수 있습니다.");
    }

    List<BinaryContent> attachments =
        attachmentRequests.stream()
            .map(a -> {
              BinaryContent saved =
                  binaryContentRepository.save(
                      new BinaryContent(a.fileName(), a.contentType(), (long) a.bytes().length));
              binaryContentStorage.put(saved.getId(), a.bytes());
              return saved;
            })
            .toList();

    Message message =
        messageRepository.save(new Message(author, channel, request.content(), attachments));

    return messageMapper.toDto(message);
  }

  @Override
  public MessageDto findById(UUID id) {
    Message message = getMessageOrThrow(id);
    return messageMapper.toDto(message);
  }

  @Override
  public List<MessageDto> findAll() {
    return messageRepository.findAll().stream()
        .sorted(Comparator.comparing(Message::getCreatedAt))
        .map(messageMapper::toDto)
        .toList();
  }

  @Override
  public List<MessageDto> findAllByChannelId(UUID channelId) {
    return messageRepository.findAllByChannelId(channelId).stream()
        .sorted(Comparator.comparing(Message::getCreatedAt))
        .map(messageMapper::toDto)
        .toList();
  }

  @Transactional
  @Override
  public MessageDto update(UUID id, MessageUpdateRequest request) {
    Message message = getMessageOrThrow(id);
    message.update(request.newContent());
    return messageMapper.toDto(message);
  }

  @Transactional
  @Override
  public void delete(UUID id) {
    Message message = getMessageOrThrow(id);
    messageRepository.deleteById(id);
  }

  @Override
  public PageResponse<MessageDto> findAllByChannelId(
      UUID channelId, Instant cursor, Pageable pageable) {
    Pageable firstPage = PageRequest.of(0, pageable.getPageSize(), pageable.getSort());

    Slice<Message> slice =
        cursor == null
            ? messageRepository.findAllByChannelId(channelId, firstPage)
            : messageRepository.findAllByChannelIdAndCreatedAtLessThan(
                channelId, cursor, firstPage);

    Instant nextCursor =
        slice.hasNext()
            ? slice.getContent().get(slice.getContent().size() - 1).getCreatedAt()
            : null;

    return pageResponseMapper.fromSlice(slice.map(messageMapper::toDto), nextCursor);
  }

  private Message getMessageOrThrow(UUID id) {
    return messageRepository
        .findById(id)
        .orElseThrow(() -> new MessageNotFoundException("존재하지 않는 메시지입니다."));
  }
}
