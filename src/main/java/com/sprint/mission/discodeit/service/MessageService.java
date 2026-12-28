
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.MessageCursor;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.MessageDto;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.InvalidChannelOperationException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageService {

    private static final int MAX_PAGE_SIZE = 50;

    private final MessageRepository repository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final BinaryContentService binaryContentService;
    private final MessageMapper mapper;
    private final PageResponseMapper pageResponseMapper;

    @Transactional(readOnly = true)
    public PageResponse<MessageDto> findAllByChannelId(
        UUID channelId,
        String cursor,
        Pageable requestedPageable
    ) {
        log.debug(
            "메시지 목록 조회: channelId={}, cursorExists={}",
            channelId,
            cursor != null && !cursor.isBlank()
        );

        if (channelId == null) {
            throw new InvalidRequestException("channelId", null);
        }

        if (!channelRepository.existsById(channelId)) {
            throw new ChannelNotFoundException(channelId);
        }

        int size = requestedPageable == null
            ? MAX_PAGE_SIZE
            : Math.min(
                Math.max(requestedPageable.getPageSize(), 1),
                MAX_PAGE_SIZE
            );

        Sort.Direction direction = Sort.Direction.DESC;

        if (requestedPageable != null
            && requestedPageable.getSort().isSorted()) {
            Sort.Order order = requestedPageable
                .getSort()
                .getOrderFor("createdAt");

            if (order == null) {
                throw new InvalidRequestException(
                    "sort",
                    "createdAt required"
                );
            }

            direction = order.getDirection();

            for (Sort.Order sortOrder : requestedPageable.getSort()) {
                if (!sortOrder.getProperty().equals("createdAt")
                    && !sortOrder.getProperty().equals("id")) {
                    throw new InvalidRequestException(
                        "sort",
                        sortOrder.getProperty()
                    );
                }
            }
        }

        Pageable pageable = PageRequest.of(
            0,
            size,
            Sort.by(
                new Sort.Order(direction, "createdAt"),
                new Sort.Order(direction, "id")
            )
        );

        MessageCursor decodedCursor;

        try {
            decodedCursor = MessageCursor.decode(cursor);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRequestException(
                "cursor",
                "invalid cursor"
            );
        }

        Slice<Message> slice;

        if (decodedCursor == null) {
            slice = repository.findByChannel_Id(
                channelId,
                pageable
            );
        } else if (direction == Sort.Direction.DESC) {
            slice = repository.findNextPageDesc(
                channelId,
                decodedCursor.createdAt(),
                decodedCursor.id(),
                pageable
            );
        } else {
            slice = repository.findNextPageAsc(
                channelId,
                decodedCursor.createdAt(),
                decodedCursor.id(),
                pageable
            );
        }

        if (slice.isEmpty()) {
            return pageResponseMapper.fromSlice(
                slice,
                mapper::toDto,
                this::encodeCursor
            );
        }

        List<UUID> ids = slice.getContent()
            .stream()
            .map(Message::getId)
            .toList();

        Map<UUID, Message> details =
            repository.findAllWithDetailsByIdIn(ids)
                .stream()
                .collect(
                    Collectors.toMap(
                        Message::getId,
                        message -> message
                    )
                );

        PageResponse<MessageDto> result =
            pageResponseMapper.fromSlice(
                slice,
                message -> mapper.toDto(
                    details.get(message.getId())
                ),
                this::encodeCursor
            );

        log.debug(
            "메시지 목록 조회 완료: channelId={}, count={}, hasNext={}",
            channelId,
            result.content().size(),
            result.hasNext()
        );

        return result;
    }

    private String encodeCursor(Message message) {
        return new MessageCursor(
            message.getCreatedAt(),
            message.getId()
        ).encode();
    }

    @Transactional
    public MessageDto create(
        MessageCreateRequest request,
        List<MultipartFile> attachments
    ) {
        log.debug("메시지 생성 시작");

        if (request == null
            || request.channelId() == null
            || request.authorId() == null) {
            throw new InvalidRequestException(
                "messageCreateRequest",
                "missing channelId or authorId"
            );
        }

        List<MultipartFile> files = attachments == null
            ? List.of()
            : attachments.stream()
                .filter(file ->
                    file != null && !file.isEmpty()
                )
                .toList();

        String content = request.content() == null
            ? ""
            : request.content();

        if (content.isBlank() && files.isEmpty()) {
            throw new InvalidRequestException(
                "content",
                "message content or attachment required"
            );
        }

        Channel channel = channelRepository
            .findById(request.channelId())
            .orElseThrow(() ->
                new ChannelNotFoundException(request.channelId())
            );

        User author = userRepository
            .findById(request.authorId())
            .orElseThrow(() ->
                new UserNotFoundException(request.authorId())
            );

        if (channel.getType() == ChannelType.PRIVATE
            && !readStatusRepository.existsByUser_IdAndChannel_Id(
            author.getId(),
            channel.getId()
        )) {
            throw new InvalidChannelOperationException(
                "비공개 채널 참여자만 메시지를 작성할 수 있습니다."
            );
        }

        Message message = new Message(
            content,
            channel,
            author
        );

        for (MultipartFile file : files) {
            message.addAttachment(binaryContentService.save(file));
        }

        Message savedMessage = repository.save(message);

        log.info(
            "메시지 생성 완료: messageId={}, channelId={}",
            savedMessage.getId(),
            channel.getId()
        );

        return mapper.toDto(savedMessage);
    }

    @Transactional
    public MessageDto update(
        UUID messageId,
        MessageUpdateRequest request
    ) {
        log.debug("메시지 수정 시작: messageId={}", messageId);

        if (request == null) {
            throw new InvalidRequestException("request", null);
        }

        Message message = requireMessage(messageId);

        String content = request.newContent() == null
            ? ""
            : request.newContent();

        if (content.isBlank()
            && message.getAttachments().isEmpty()) {
            throw new InvalidRequestException(
                "newContent",
                "message content or attachment required"
            );
        }

        message.update(content);

        log.info("메시지 수정 완료: messageId={}", messageId);

        return mapper.toDto(message);
    }

    @Transactional
    public void delete(UUID messageId) {
        log.debug("메시지 삭제 시작: messageId={}", messageId);

        Message message = requireMessage(messageId);
        deleteMessageAndAttachments(message);

        log.info("메시지 삭제 완료: messageId={}", messageId);
    }

    @Transactional
    public void deleteAllByChannel(UUID channelId) {
        List<Message> messages =
            repository.findAllForDeletionByChannelId(channelId);

        for (Message message : messages) {
            deleteMessageAndAttachments(message);
        }

        repository.flush();

        log.info(
            "채널 메시지 삭제 완료: channelId={}, count={}",
            channelId,
            messages.size()
        );
    }

    private Message requireMessage(UUID messageId) {
        if (messageId == null) {
            throw new InvalidRequestException("messageId", null);
        }

        return repository.findById(messageId)
            .orElseThrow(() ->
                new MessageNotFoundException(messageId)
            );
    }

    private void deleteMessageAndAttachments(Message message) {
        for (BinaryContent attachment : message.getAttachments()) {
            binaryContentService.scheduleFileDeletion(
                attachment.getId()
            );
        }

        repository.delete(message);
    }
}
