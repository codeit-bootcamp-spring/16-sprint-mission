package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.common.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageDto;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.DataCleanupService;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class BasicMessageService implements MessageService {

    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final ReadStatusRepository readStatusRepository;
    private final DataCleanupService dataCleanupService;
    private final BinaryContentStorage binaryContentStorage;
    private final MessageMapper messageMapper;
    private final PageResponseMapper pageResponseMapper;

    @Override
    @Transactional(rollbackFor = IOException.class)
    public MessageDto createMessage(
            MessageCreateRequest dto,
            List<MultipartFile> attachments
    ) throws IOException {
        User user = findUserEntity(dto.authorId());
        Channel channel = findChannelEntity(dto.channelId());

        if (channel.getType() == ChannelType.PRIVATE
                && readStatusRepository.findByUserIdAndChannelId(
                user.getId(), channel.getId()).isEmpty()) {
            throw new BusinessLogicException(
                    ExceptionCode.USER_NOT_PARTICIPANT
            );
        }

        String content = dto.content();

        boolean hasContent = content != null && !content.isBlank();
        boolean hasAttachments = attachments != null
                && attachments.stream().anyMatch(file -> !file.isEmpty());

        if (!hasContent && !hasAttachments) {
            throw new IllegalArgumentException(
                    "메시지 내용 또는 첨부 파일은 필수입니다."
            );
        }

        List<BinaryContent> binaryContents = new ArrayList<>();
        List<byte[]> attachmentBytes = new ArrayList<>();

        if (attachments != null) {
            for (MultipartFile attachment : attachments) {
                if (attachment.isEmpty()) {
                    continue;
                }

                BinaryContent binaryContent = new BinaryContent(
                        attachment.getOriginalFilename(),
                        attachment.getSize(),
                        attachment.getContentType()
                );

                binaryContents.add(binaryContent);
                attachmentBytes.add(attachment.getBytes());
            }
        }

        Message message = new Message(
                content,
                channel,
                user,
                binaryContents
        );

        Message savedMessage = messageRepository.save(message);

        for (int i = 0; i < binaryContents.size(); i++) {
            binaryContentStorage.put(
                    binaryContents.get(i).getId(),
                    attachmentBytes.get(i)
            );
        }

        return messageMapper.messageToMessageDto(savedMessage);
    }

    @Override
    @Transactional(readOnly = true)
    public MessageDto findMessage(UUID messageId) {
        Message message = findMessageEntity(messageId);

        return messageMapper.messageToMessageDto(message);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MessageDto> findAllMessagesByChannelId(
            UUID channelId,
            Instant cursor,
            Pageable pageable
    ) {
        findChannelEntity(channelId);

        Pageable cursorPageable = PageRequest.of(
                0,
                pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Slice<Message> messages;

        if (cursor == null) {
            messages = messageRepository.findByChannelId(
                    channelId, cursorPageable
            );
        } else {
            messages = messageRepository.findByChannelIdAndCreatedAtBefore(
                    channelId, cursor, cursorPageable
            );
        }

        Instant nextCursor = null;

        if (messages.hasNext() && messages.hasContent()) {
            List<Message> content = messages.getContent();

            nextCursor = content.get(content.size() - 1)
                    .getCreatedAt();
        }

        Slice<MessageDto> messageDtos =
                messages.map(messageMapper::messageToMessageDto);

        return pageResponseMapper.fromSlice(messageDtos, nextCursor);
    }

    @Override
    @Transactional
    public MessageDto updateMessage(
            UUID messageId,
            MessageUpdateRequest dto
    ) {
        Message message = findMessageEntity(messageId);

        message.updateContent(dto.newContent());

        return messageMapper.messageToMessageDto(message);
    }

    @Override
    @Transactional
    public void deleteMessage(UUID messageId) {
        dataCleanupService.deleteMessageData(messageId);
    }

    private Message findMessageEntity(UUID messageId) {
        return messageRepository.findById(messageId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.MESSAGE_NOT_FOUND, messageId));
    }

    private Channel findChannelEntity(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.CHANNEL_NOT_FOUND, channelId));
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessLogicException(
                                ExceptionCode.USER_NOT_FOUND, userId));
    }
}