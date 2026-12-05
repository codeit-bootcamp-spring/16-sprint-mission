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
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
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
        if (channelId == null
                || !channelRepository.existsById(channelId)) {
            throw new ResourceNotFoundException(
                    "채널을 찾을 수 없습니다."
            );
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
                throw new IllegalArgumentException(
                        "createdAt 기준으로 정렬해야 합니다."
                );
            }

            direction = order.getDirection();
        }

        // createdAt과 id의 정렬 방향을 일치시킨다.
        Pageable pageable = PageRequest.of(
                0,
                size,
                Sort.by(
                        new Sort.Order(direction, "createdAt"),
                        new Sort.Order(direction, "id")
                )
        );

        MessageCursor decodedCursor =
                MessageCursor.decode(cursor);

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

        // 먼저 Slice로 조회한 메시지 ID를 가져온다.
        List<UUID> ids = slice.getContent()
                .stream()
                .map(Message::getId)
                .toList();

        // 필요한 연관 엔티티를 한 번에 조회해 N+1을 방지한다.
        Map<UUID, Message> details =
                repository.findAllWithDetailsByIdIn(ids)
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        Message::getId,
                                        message -> message
                                )
                        );

        return pageResponseMapper.fromSlice(
                slice,
                message -> mapper.toDto(
                        details.get(message.getId())
                ),
                this::encodeCursor
        );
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
        if (request == null
                || request.channelId() == null
                || request.authorId() == null) {
            throw new IllegalArgumentException(
                    "작성자 또는 채널 ID가 필요합니다."
            );
        }

        List<MultipartFile> files = attachments == null
                ? List.of()
                : attachments.stream()
                .filter(
                        file -> file != null
                                && !file.isEmpty()
                )
                .toList();

        String content = request.content() == null
                ? ""
                : request.content();

        if (content.isBlank() && files.isEmpty()) {
            throw new IllegalArgumentException(
                    "메시지 내용 또는 첨부파일이 필요합니다."
            );
        }

        Channel channel = channelRepository
                .findById(request.channelId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "채널을 찾을 수 없습니다."
                        )
                );

        User author = userRepository
                .findById(request.authorId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "작성자를 찾을 수 없습니다."
                        )
                );

        if (channel.getType() == ChannelType.PRIVATE
                && !readStatusRepository
                .existsByUser_IdAndChannel_Id(
                        author.getId(),
                        channel.getId()
                )) {
            throw new IllegalArgumentException(
                    "비공개 채널에 참여한 사용자만 메시지를 작성할 수 있습니다."
            );
        }

        Message message = new Message(
                content,
                channel,
                author
        );

        for (MultipartFile file : files) {
            message.addAttachment(
                    binaryContentService.save(file)
            );
        }

        return mapper.toDto(
                repository.save(message)
        );
    }

    @Transactional
    public MessageDto update(
            UUID messageId,
            MessageUpdateRequest request
    ) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "수정 내용이 없습니다."
            );
        }

        Message message = repository.findById(messageId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "메시지를 찾을 수 없습니다."
                        )
                );

        String content = request.newContent() == null
                ? ""
                : request.newContent();

        if (content.isBlank()
                && message.getAttachments().isEmpty()) {
            throw new IllegalArgumentException(
                    "메시지 내용 또는 첨부파일이 필요합니다."
            );
        }

        message.update(content);

        return mapper.toDto(message);
    }

    @Transactional
    public void delete(UUID messageId) {
        Message message = repository.findById(messageId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "메시지를 찾을 수 없습니다."
                        )
                );

        deleteMessageAndAttachments(message);
    }

    @Transactional
    public void deleteAllByChannel(UUID channelId) {
        List<Message> messages =
                repository.findAllForDeletionByChannelId(
                        channelId
                );

        for (Message message : messages) {
            deleteMessageAndAttachments(message);
        }

        repository.flush();
    }

    private void deleteMessageAndAttachments(
            Message message
    ) {
        for (BinaryContent attachment
                : message.getAttachments()) {
            binaryContentService.scheduleFileDeletion(
                    attachment.getId()
            );
        }

        // Message 엔티티의 cascade 및 orphanRemoval로
        // BinaryContent 메타데이터도 함께 정리한다.
        repository.delete(message);
    }
}