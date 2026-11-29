package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.service.MessageService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicMessageService implements MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final ReadStatusRepository readStatusRepository;

    @Override
    public MessageDto create(MessageCreateRequest request) {
        synchronized (channelRepository) {
            if (request == null) {
                throw new IllegalArgumentException("Message create request cannot be null.");
            }

            userRepository.findById(request.authorId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Author with id " + request.authorId() + " not found"));
            Channel channel = channelRepository.findById(request.channelId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Channel with id " + request.channelId() + " not found"));

            if (channel.getType() == ChannelType.PRIVATE
                    && readStatusRepository.findByUserIdAndChannelId(
                            request.authorId(), request.channelId()
                    ).isEmpty()) {
                throw new IllegalArgumentException("비공개 채널 참여자만 메시지를 작성할 수 있습니다.");
            }

            List<BinaryContent> attachments = new ArrayList<>();
            List<UUID> attachmentIds = new ArrayList<>();
            for (BinaryContentCreateRequest attachmentRequest : request.attachments()) {
                if (attachmentRequest == null) {
                    throw new IllegalArgumentException("Attachment request cannot be null.");
                }
                BinaryContent attachment = new BinaryContent(
                        attachmentRequest.fileName(),
                        attachmentRequest.contentType(),
                        attachmentRequest.data()
                );
                attachments.add(attachment);
                attachmentIds.add(attachment.getId());
            }

            Message message = new Message(
                    request.content(), request.authorId(), request.channelId(), attachmentIds
            );
            if (messageRepository.existsById(message.getId())) {
                throw new IllegalArgumentException("이미 등록된 ID입니다: " + message.getId());
            }

            Instant previousLastMessageAt = channel.getLastMessageAt();
            boolean messageSaveAttempted = false;
            try {
                attachments.forEach(binaryContentRepository::save);
                messageSaveAttempted = true;
                messageRepository.save(message);
                if (previousLastMessageAt == null || message.getCreatedAt().isAfter(previousLastMessageAt)) {
                    channel.updateLastMessageAt(message.getCreatedAt());
                    channelRepository.save(channel);
                }
                return toDto(message);
            } catch (RuntimeException exception) {
                channel.updateLastMessageAt(previousLastMessageAt);
                boolean messageRemoved = !messageSaveAttempted;
                if (messageSaveAttempted) {
                    try {
                        messageRepository.deleteById(message.getId());
                        messageRemoved = !messageRepository.existsById(message.getId());
                    } catch (RuntimeException rollbackFailure) {
                        exception.addSuppressed(rollbackFailure);
                    }
                    if (!messageRemoved) {
                        channel.updateLastMessageAt(
                                previousLastMessageAt == null || message.getCreatedAt().isAfter(previousLastMessageAt)
                                        ? message.getCreatedAt() : previousLastMessageAt);
                    }
                    try {
                        channelRepository.save(channel);
                    } catch (RuntimeException rollbackFailure) {
                        exception.addSuppressed(rollbackFailure);
                    }
                }
                if (messageRemoved) {
                    for (BinaryContent attachment : attachments) {
                        try {
                            binaryContentRepository.deleteById(attachment.getId());
                        } catch (RuntimeException rollbackFailure) {
                            exception.addSuppressed(rollbackFailure);
                        }
                    }
                }
                throw exception;
            }
        }
    }

    private MessageDto toDto(Message message) {
        return new MessageDto(
                message.getId(),
                message.getContent(),
                message.getAuthorId(),
                message.getChannelId(),
                message.getAttachmentIds(),
                message.getCreatedAt(),
                message.getUpdatedAt()
        );
    }

    @Override
    public Message findById(UUID id) {
        synchronized (channelRepository) {
            return messageRepository.findById(id)
                    .filter(message -> !message.isDeletionPending())
                    .orElseThrow(() -> new ResourceNotFoundException("Message with id " + id + " not found"));
        }
    }

    @Override
    public List<Message> findAllByChannelId(UUID channelId) {
        synchronized (channelRepository) {
            channelRepository.findById(channelId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Not Found channel id: " + channelId));
            return messageRepository.findAll().stream()
                    .filter(message -> !message.isDeletionPending())
                    .filter(message -> message.getChannelId().equals(channelId))
                    .sorted(Comparator.comparing(Message::getCreatedAt))
                    .toList();
        }
    }

    @Override
    public void update(MessageUpdateRequest request) {
        synchronized (channelRepository) {
            if (request == null) {
                throw new IllegalArgumentException("Message update request cannot be null.");
            }
            if (request.messageId() == null) {
                throw new IllegalArgumentException("Message ID cannot be null.");
            }
            Message existingMessage = findById(request.messageId());
            existingMessage.update(request.content());
            messageRepository.save(existingMessage);
        }
    }

    @Override
    public void delete(UUID id) {
        synchronized (channelRepository) {
            Message message = messageRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Message with id " + id + " not found"));
            Channel channel = channelRepository.findById(message.getChannelId()).orElse(null);
            Instant latest = channel == null ? null : channel.getLastMessageAt();
            if (channel != null && (latest == null || latest.equals(message.getCreatedAt()))) {
                latest = messageRepository.findAll().stream()
                        .filter(candidate -> !candidate.getId().equals(id) && !candidate.isDeletionPending())
                        .filter(candidate -> candidate.getChannelId().equals(message.getChannelId()))
                        .map(Message::getCreatedAt)
                        .max(Instant::compareTo)
                        .orElse(null);
            }
            deleteMessage(message, channel, latest);
        }
    }

    @Override
    public void deleteAllByChannelId(UUID channelId) {
        synchronized (channelRepository) {
            Channel channel = channelRepository.findById(channelId)
                    .orElseThrow(() -> new ResourceNotFoundException("Channel with id " + channelId + " not found"));
            List<Message> messages = messageRepository.findAll().stream()
                    .filter(message -> message.getChannelId().equals(channelId))
                    .toList();
            // One repository scan; counts also handle messages with identical timestamps.
            TreeMap<Instant, Integer> remainingTimes = new TreeMap<>();
            for (Message message : messages) {
                if (!message.isDeletionPending()) {
                    remainingTimes.merge(message.getCreatedAt(), 1, Integer::sum);
                }
            }
            for (Message message : messages) {
                if (!message.isDeletionPending()) {
                    remainingTimes.computeIfPresent(message.getCreatedAt(),
                            (time, count) -> count == 1 ? null : count - 1);
                }
                Instant latest = remainingTimes.isEmpty() ? null : remainingTimes.lastKey();
                deleteMessage(message, channel, latest);
            }
        }
    }

    private void deleteMessage(Message message, Channel channel, Instant latest) {
        Instant previousLastMessageAt = channel == null ? null : channel.getLastMessageAt();
        boolean channelChanged = channel != null && !Objects.equals(previousLastMessageAt, latest);
        if (channelChanged) {
            channel.updateLastMessageAt(latest);
            try {
                channelRepository.save(channel);
            } catch (RuntimeException exception) {
                channel.updateLastMessageAt(previousLastMessageAt);
                throw exception;
            }
        }
        try {
            if (!message.isDeletionPending()) {
                message.markDeletionPending();
                messageRepository.save(message);
            }
        } catch (RuntimeException exception) {
            message.cancelDeletionPending();
            if (channelChanged) {
                channel.updateLastMessageAt(previousLastMessageAt);
                try {
                    channelRepository.save(channel);
                } catch (RuntimeException rollbackFailure) {
                    exception.addSuppressed(rollbackFailure);
                }
            }
            throw exception;
        }
        // Preserve the IDs until all attachments are removed; retries are idempotent.
        message.getAttachmentIds().forEach(binaryContentRepository::deleteById);
        messageRepository.deleteById(message.getId());
    }

    @PostConstruct
    public void retryPendingDeletions() {
        synchronized (channelRepository) {
            for (Message message : messageRepository.findAll()) {
                if (message.isDeletionPending()) {
                    try {
                        delete(message.getId());
                    } catch (RuntimeException exception) {
                        log.error("보류 중인 메시지 삭제를 완료하지 못했습니다. messageId={}",
                                message.getId(), exception);
                    }
                }
            }
        }
    }
}
