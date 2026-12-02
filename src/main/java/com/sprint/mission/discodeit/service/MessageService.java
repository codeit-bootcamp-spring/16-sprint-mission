package com.sprint.mission.discodeit.service;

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

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MessageService {

    private static final int DEFAULT_PAGE_SIZE = 50;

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
            Instant cursor,
            Pageable requestedPageable
    ) {
        if (channelId == null
                || !channelRepository.existsById(channelId)) {
            throw new ResourceNotFoundException(
                    "채널을 찾을 수 없습니다."
            );
        }

        int size = requestedPageable == null
                ? DEFAULT_PAGE_SIZE
                : requestedPageable.getPageSize();

        if (size < 1) {
            throw new IllegalArgumentException(
                    "페이지 크기는 1 이상이어야 합니다."
            );
        }

        Sort requestedSort = requestedPageable == null
                ? Sort.unsorted()
                : requestedPageable.getSort();

        for (Sort.Order order : requestedSort) {
            if (!order.getProperty().equals("createdAt")) {
                throw new IllegalArgumentException(
                        "커서 페이지네이션은 createdAt 정렬만 지원합니다."
                );
            }
        }

        Sort.Order createdAtOrder =
                requestedSort.getOrderFor("createdAt");

        Sort.Direction direction = createdAtOrder == null
                ? Sort.Direction.DESC
                : createdAtOrder.getDirection();

        Pageable pageable = PageRequest.of(
                0,
                size,
                Sort.by(
                        direction,
                        "createdAt",
                        "id"
                )
        );

        Slice<Message> slice;

        if (cursor == null) {
            slice = repository.findByChannel_Id(
                    channelId,
                    pageable
            );
        } else if (direction == Sort.Direction.ASC) {
            slice = repository
                    .findByChannel_IdAndCreatedAtGreaterThan(
                            channelId,
                            cursor,
                            pageable
                    );
        } else {
            slice = repository
                    .findByChannel_IdAndCreatedAtLessThan(
                            channelId,
                            cursor,
                            pageable
                    );
        }

        if (slice.isEmpty()) {
            return pageResponseMapper.fromSlice(
                    slice,
                    mapper::toDto,
                    message -> message.getCreatedAt().toString()
            );
        }

        List<UUID> messageIds = slice.getContent()
                .stream()
                .map(Message::getId)
                .toList();

        Map<UUID, Message> messageDetails = repository
                .findAllWithDetailsByIdIn(messageIds)
                .stream()
                .collect(Collectors.toMap(
                        Message::getId,
                        message -> message
                ));

        return pageResponseMapper.fromSlice(
                slice,
                message -> mapper.toDto(
                        messageDetails.get(message.getId())
                ),
                message -> message.getCreatedAt().toString()
        );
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
                .filter(file ->
                        file != null && !file.isEmpty()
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
                .orElseThrow(() -> new ResourceNotFoundException(
                        "채널을 찾을 수 없습니다."
                ));

        User author = userRepository
                .findById(request.authorId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "작성자를 찾을 수 없습니다."
                ));

        boolean joined = readStatusRepository
                .existsByUser_IdAndChannel_Id(
                        author.getId(),
                        channel.getId()
                );

        if (channel.getType() == ChannelType.PRIVATE && !joined) {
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
            BinaryContent attachment =
                    binaryContentService.save(file);

            message.addAttachment(attachment);
        }

        Message saved = repository.save(message);

        return mapper.toDto(saved);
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
                .orElseThrow(() -> new ResourceNotFoundException(
                        "메시지를 찾을 수 없습니다."
                ));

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
                .orElseThrow(() -> new ResourceNotFoundException(
                        "메시지를 찾을 수 없습니다."
                ));

        deleteMessageAndAttachments(message);
    }

    @Transactional
    public void deleteAllByChannel(UUID channelId) {
        List<Message> messages = repository
                .findAllForDeletionByChannelId(channelId);

        for (Message message : messages) {
            deleteMessageAndAttachments(message);
        }

        repository.flush();
    }

    private void deleteMessageAndAttachments(Message message) {
        List<UUID> attachmentIds = message.getAttachments()
                .stream()
                .map(BinaryContent::getId)
                .toList();

        // Message.attachments의 cascade = ALL에 의해
        // BinaryContent 메타데이터 삭제도 함께 전파된다.
        repository.delete(message);

        // DB 커밋 후 실제 디스크 파일을 삭제한다.
        for (UUID attachmentId : attachmentIds) {
            binaryContentService.scheduleFileDeletion(
                    attachmentId
            );
        }
    }
}