package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicMessageService implements MessageService {

  private final MessageRepository messageRepository;
  private final ChannelRepository channelRepository;
  private final UserRepository userRepository;
  private final UserService userService;
  private final BinaryContentService binaryContentService;
  private final BinaryContentStorage binaryContentStorage;
  private final MessageMapper messageMapper;
  private final PageResponseMapper pageResponseMapper;

  @Override
  @Transactional
  public MessageDto create(
          MessageCreateRequest request,
          List<BinaryContentCreateRequest> attachmentRequests
  ) {
    UUID channelId = request.channelId();
    Channel channel = channelRepository.findById(channelId)
            .orElseThrow(() -> new NoSuchElementException(
                    "Channel with id " + channelId + " does not exist"));

    UUID authorId = request.authorId();
    User author = userRepository.findById(authorId)
            .orElseThrow(() -> new NoSuchElementException(
                    "Author with id " + authorId + " does not exist"));

    List<BinaryContent> attachments = attachmentRequests.stream()
            .map(this::storeAttachment)
            .collect(Collectors.toCollection(ArrayList::new));

    Message message = new Message(request.content(), channel, author, attachments);
    return toDto(messageRepository.save(message));
  }

  @Override
  public MessageDto find(UUID messageId) {
    return toDto(findMessageOrThrow(messageId));
  }

  @Override
  public PageResponse<MessageDto> findAllByChannelId(UUID channelId, int page) {
    Pageable pageable = PageRequest.of(
            page, 50, Sort.by(Sort.Direction.DESC, "createdAt", "id"));

    Slice<MessageDto> messages = messageRepository
            .findAllByChannelId(channelId, pageable)
            .map(this::toDto);

    return pageResponseMapper.fromSlice(messages);
  }

  @Override
  @Transactional
  public MessageDto update(UUID messageId, MessageUpdateRequest request) {
    Message message = findMessageOrThrow(messageId);
    message.update(request.newContent());

    // Auditing이 채운 수정 시각을 응답 DTO에 담기 위해 먼저 반영해.
    messageRepository.flush();

    return toDto(message);
  }

  @Override
  @Transactional
  public void delete(UUID messageId) {
    messageRepository.delete(findMessageOrThrow(messageId));
  }

  private Message findMessageOrThrow(UUID messageId) {
    return messageRepository.findById(messageId)
            .orElseThrow(() -> new NoSuchElementException(
                    "Message with id " + messageId + " not found"));
  }

  private BinaryContent storeAttachment(BinaryContentCreateRequest request) {
    byte[] bytes = request.bytes();
    BinaryContent attachment = new BinaryContent(
            request.fileName(), (long) bytes.length, request.contentType());

    binaryContentStorage.put(attachment.getId(), bytes);
    return attachment;
  }

  private MessageDto toDto(Message message) {
    User author = message.getAuthor();
    UserDto authorDto = author == null ? null : userService.find(author.getId());

    List<BinaryContentDto> attachments = message.getAttachments().stream()
            .map(attachment -> binaryContentService.find(attachment.getId()))
            .toList();

    return messageMapper.toDto(message, authorDto, attachments);
  }
}