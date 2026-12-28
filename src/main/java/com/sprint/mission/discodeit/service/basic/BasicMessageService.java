package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.dto.MessageCursor;
import com.sprint.mission.discodeit.dto.response.OffsetPageResponse;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
@Slf4j
public class BasicMessageService implements MessageService {

    private static final int MESSAGE_PAGE_SIZE = 50;
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final ReadStatusRepository readStatusRepository;
    private final UserDtoReader userDtoReader;
    private final BinaryContentMapper binaryContentMapper;
    private final MessageMapper messageMapper;
    private final PageResponseMapper pageResponseMapper;
    private final BinaryContentService binaryContentService;

    @Override
    public MessageDto create(MessageCreateRequest request) {
        if (request == null) {
            throw new InvalidInputException("Message create request cannot be null.");
        }

        log.debug("메시지 생성 처리 channelId={} attachmentCount={}", request.channelId(), request.attachments().size());
        User author = userRepository.findById(request.authorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Author with id " + request.authorId() + " not found"));
        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Channel with id " + request.channelId() + " not found"));

        if (channel.getType() == ChannelType.PRIVATE
                && readStatusRepository.findByUser_IdAndChannel_Id(author.getId(), channel.getId()).isEmpty()) {
            throw new InvalidInputException("비공개 채널 참여자만 메시지를 작성할 수 있습니다.");
        }

        List<BinaryContent> attachments = new ArrayList<>();
        for (BinaryContentCreateRequest file : request.attachments()) {
            if (file == null) {
                throw new InvalidInputException("Attachment request cannot be null.");
            }
            attachments.add(binaryContentService.create(file));
        }

        Message message = new Message(request.content(), author, channel, attachments);
        Message saved = messageRepository.saveAndFlush(message);
        UUID authorId = saved.getAuthorId();
        UserDto authorDto = authorId == null ? null : userDtoReader.findById(authorId);
        List<BinaryContentDto> attachmentDtos = saved.getAttachments().stream()
                .map(binaryContentMapper::toDto)
                .toList();
        return messageMapper.toDto(saved, authorDto, attachmentDtos);
    }

    @Override
    @Transactional(readOnly = true)
    public OffsetPageResponse<MessageDto> findAllByChannelId(UUID channelId, int page) {
        if (page < 0) {
            throw new InvalidInputException("page는 0 이상이어야 합니다.");
        }
        validateChannelExists(channelId);
        var slice = toDtoSlice(messageRepository.findByChannel_Id(
                channelId, PageRequest.of(page, MESSAGE_PAGE_SIZE, NEWEST_FIRST)));
        return new OffsetPageResponse<>(slice.getContent(), slice.getNumber(), slice.getSize(), slice.hasNext(), null);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MessageDto> findAllByChannelId(UUID channelId, MessageCursor cursor, int size) {
        if (size < 1 || size > MESSAGE_PAGE_SIZE) {
            throw new InvalidInputException("size는 1 이상 50 이하여야 합니다.");
        }
        validateChannelExists(channelId);

        var page = PageRequest.of(0, size, NEWEST_FIRST);
        Slice<Message> slice;
        if (cursor == null) {
            slice = messageRepository.findByChannel_Id(channelId, page);
        } else if (cursor.id() != null) {
            slice = messageRepository.findBeforeCursor(
                    channelId, cursor.createdAt(), cursor.id(), PageRequest.of(0, size));
        } else {
            var ids = messageRepository.findIdsAtTimestamp(channelId, cursor.createdAt(), PageRequest.of(0, 2));
            if (ids.size() > 1) {
                throw new InvalidInputException(
                        "같은 작성 시각의 메시지가 여러 건입니다. 다음 페이지를 조회하려면 cursorId를 함께 보내주세요.");
            }
            slice = messageRepository.findByChannel_IdAndCreatedAtLessThan(channelId, cursor.createdAt(), page);
        }

        return pageResponseMapper.fromSlice(toDtoSlice(slice),
                last -> new MessageCursor(last.createdAt(), last.id()));
    }

    private void validateChannelExists(UUID channelId) {
        if (!channelRepository.existsById(channelId)) {
            throw new ResourceNotFoundException("Channel with id " + channelId + " not found");
        }
    }

    private Slice<MessageDto> toDtoSlice(Slice<Message> slice) {
        List<MessageDto> content = slice.isEmpty() ? List.of() : toMessageDtos(slice.getContent());
        return new SliceImpl<>(content, slice.getPageable(), slice.hasNext());
    }

    private List<MessageDto> toMessageDtos(List<Message> messages) {

        var attachmentsByMessage = messageRepository.findAttachmentIds(messages.stream().map(Message::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(MessageRepository.AttachmentId::getMessageId,
                        Collectors.mapping(MessageRepository.AttachmentId::getAttachmentId, Collectors.toList())));
        List<UUID> attachmentIds = attachmentsByMessage.values().stream().flatMap(List::stream).distinct().toList();
        Map<UUID, BinaryContentDto> attachments = findAttachmentDtos(attachmentIds);
        List<UUID> authorIds = messages.stream().map(Message::getAuthorId).filter(Objects::nonNull).distinct().toList();
        Map<UUID, UserDto> authors = userDtoReader.findByIds(authorIds);

        return messages.stream()
                .map(message -> {
                    UUID authorId = message.getAuthorId();
                    UserDto author = authorId == null ? null : authors.get(authorId);
                    List<UUID> ids = attachmentsByMessage.getOrDefault(message.getId(), List.of());
                    return messageMapper.toDto(message, author, resolveAttachments(ids, attachments));
                })
                .toList();
    }

    @Override
    public MessageDto update(MessageUpdateRequest request) {
        if (request == null) {
            throw new InvalidInputException("Message update request cannot be null.");
        }
        if (request.messageId() == null) {
            throw new InvalidInputException("Message ID cannot be null.");
        }

        log.debug("메시지 수정 처리 messageId={}", request.messageId());
        Message message = findMessage(request.messageId());
        message.update(request.content());
        messageRepository.flush();
        List<UUID> attachmentIds = messageRepository.findAttachmentIds(List.of(message.getId())).stream()
                .map(MessageRepository.AttachmentId::getAttachmentId)
                .toList();
        UUID authorId = message.getAuthorId();
        UserDto author = authorId == null ? null : userDtoReader.findByIds(List.of(authorId)).get(authorId);
        return messageMapper.toDto(message, author, resolveAttachments(attachmentIds, findAttachmentDtos(attachmentIds)));
    }

    @Override
    public void delete(UUID id) {
        log.debug("메시지 삭제 처리 messageId={}", id);
        deleteMessages(List.of(findMessage(id)));
    }

    @Override
    public void deleteAllByChannelId(UUID channelId) {
        if (!channelRepository.existsById(channelId)) {
            throw new ResourceNotFoundException("Channel with id " + channelId + " not found");
        }
        deleteMessages(messageRepository.findAllByChannel_IdOrderByCreatedAtAsc(channelId));
    }

    private Message findMessage(UUID id) {
        return messageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Message with id " + id + " not found"));
    }

    private void deleteMessages(List<Message> messages) {
        if (messages.isEmpty()) {
            return;
        }
        List<UUID> messageIds = messages.stream().map(Message::getId).toList();
        List<UUID> attachmentIds = messageRepository.findAttachmentIds(messageIds).stream()
                .map(MessageRepository.AttachmentId::getAttachmentId)
                .distinct()
                .toList();

        messageRepository.deleteAll(messages);
        if (!attachmentIds.isEmpty()) {
            binaryContentService.deleteUnreferencedByIds(attachmentIds);
        }
    }

    private Map<UUID, BinaryContentDto> findAttachmentDtos(List<UUID> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return binaryContentRepository.findAllMetadataByIds(ids).stream()
                .map(binaryContentMapper::toDto)
                .collect(Collectors.toMap(BinaryContentDto::id, Function.identity()));
    }

    private List<BinaryContentDto> resolveAttachments(List<UUID> ids, Map<UUID, BinaryContentDto> attachments) {
        return ids.stream().map(attachments::get).filter(Objects::nonNull).toList();
    }
}
