package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.message.MessageCreateRequestDto;
import com.sprint.mission.discodeit.dto.message.MessageResponseDto;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequestDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.MessageType;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.base.BaseEntity;
import com.sprint.mission.discodeit.exception.BusinessLogicException;
import com.sprint.mission.discodeit.exception.ExceptionCode;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.DataCleanupService;
import com.sprint.mission.discodeit.service.MessageService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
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

    @Override
    @Transactional
    public MessageResponseDto createMessage(
            MessageCreateRequestDto dto,
            List<MultipartFile> attachments
    ) throws IOException {
        User user = findUserEntity(dto.getAuthorId());
        Channel channel = findChannelEntity(dto.getChannelId());

        if (channel.getType() == ChannelType.PRIVATE
                && readStatusRepository.findByUserIdAndChannelId(user.getId(), channel.getId()).isEmpty()) {
            throw new BusinessLogicException(ExceptionCode.USER_NOT_PARTICIPANT);
        }

        String content = dto.getContent();

        boolean hasContent = content != null && !content.isBlank();
        boolean hasAttachments = attachments != null
                && attachments.stream().anyMatch(file -> !file.isEmpty());

        if (!hasContent && !hasAttachments) {
            throw new IllegalArgumentException(
                    "메시지 내용 또는 첨부 파일은 필수입니다."
            );
        }

        List<BinaryContent> binaryContents = new ArrayList<>();

        if (attachments != null) {
            for (MultipartFile attachment : attachments) {
                if (attachment.isEmpty()) {
                    continue;
                }

                BinaryContent binaryContent = new BinaryContent(
                        attachment.getOriginalFilename(),
                        attachment.getContentType(),
                        attachment.getBytes()
                );

                binaryContents.add(binaryContent);
            }
        }

        Message message = new Message(
                content,
                channel,
                user,
                binaryContents
        );

        Message savedMessage = messageRepository.save(message);

        return toResponseDto(savedMessage);
    }

    @Override
    @Transactional(readOnly = true)
    public MessageResponseDto findMessage(UUID messageId) {
        Message message = findMessageEntity(messageId);

        return toResponseDto(message);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageResponseDto> findAllMessagesByChannelId(UUID channelId) {
        findChannelEntity(channelId);

        return messageRepository.findByChannelId(channelId)
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    @Override
    @Transactional
    public MessageResponseDto updateMessage(
            UUID messageId,
            MessageUpdateRequestDto dto
    ) {
        Message message = findMessageEntity(messageId);

        message.updateContent(dto.getNewContent());

        return toResponseDto(message);
    }

    @Override
    @Transactional
    public void deleteMessage(UUID messageId) {
        dataCleanupService.deleteMessageData(messageId);
    }

    private Message findMessageEntity(UUID messageId) {
        return messageRepository.findById(messageId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.MESSAGE_NOT_FOUND, messageId));
    }

    private Channel findChannelEntity(UUID channelId) {
        return channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.CHANNEL_NOT_FOUND, channelId));
    }

    private User findUserEntity(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new BusinessLogicException(ExceptionCode.USER_NOT_FOUND, userId));
    }

    private MessageResponseDto toResponseDto(Message message) {
        return MessageResponseDto.builder()
                .id(message.getId())
                .createdAt(message.getCreatedAt())
                .updatedAt(message.getUpdatedAt())
                .content(message.getContent())
                .channelId(message.getChannel().getId())
                .authorId(message.getAuthor().getId())
                .attachmentIds(message.getAttachments().stream()
                        .map(BaseEntity::getId)
                        .toList())
                .build();
    }
}
