package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.message.*;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

@RequiredArgsConstructor
@Service
@Transactional
public class BasicMessageService implements MessageService {
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage storage;
    private final MessageMapper messageMapper;
    private final PageableMapper pageableMapper;

    @Override
    public MessageDto create(MessageCreateRequest createRequest,
                             List<MultipartFile> attachments) {
        UUID authorId = createRequest.authorId();
        UUID channelId = createRequest.channelId();
        String content = createRequest.content();

        User author = this.userRepository.findById(authorId)
                .orElseThrow(() -> new NoSuchElementException("메세지를 보내는 사용자가 존재하지 않습니다."));
        Channel channel = this.channelRepository.findById(channelId)
                .orElseThrow(() -> new NoSuchElementException("메세지를 보낼 채널이 존재하지 않습니다."));

        Message message = new Message(author, channel, content);

        if (attachments != null && !attachments.isEmpty()) {
            attachments.forEach(attachment -> {
                String fileName = attachment.getOriginalFilename();
                Long size = attachment.getSize();
                String contentType = attachment.getContentType();
                BinaryContent binaryContent = new BinaryContent(fileName, size, contentType);
                this.binaryContentRepository.save(binaryContent);

                try {
                    this.storage.put(binaryContent.getId(), attachment.getBytes());
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                message.addAttachment(binaryContent);
            });
        }
        this.messageRepository.save(message);
        return messageMapper.toDto(message);
    }

    @Override
    public MessageDto update(UUID id, MessageUpdateRequest updateRequest) {
        String newContent = updateRequest.newContent();

        Message message = this.messageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("수정할 메세지가 존재하지 않습니다."));
        message.update(newContent);
        return messageMapper.toDto(message);
    }

    @Transactional(readOnly = true)
    @Override
    public MessageDto findById(UUID id) {
        Message message = this.messageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("조회할 메세지가 없습니다."));
        return messageMapper.toDto(message);
    }

    @Transactional(readOnly = true)
    @Override
    public PageResponse<MessageDto> findMessagesByChannelIdWithCursor(MessagePageRequest pageRequest, Pageable pageable) {
        UUID channelId = pageRequest.channelId();
        Instant cursor = pageRequest.cursor() != null ? pageRequest.cursor() : Instant.now();
        int size = pageable.getPageSize();

        Slice<Message> slice = this.messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(channelId, cursor, pageable);
        Instant nextCursor = null;
        if (slice.hasNext()) {
            Message lastMessage = slice.getContent().get(size - 1);
            nextCursor = lastMessage.getCreatedAt();
        }

        return pageableMapper.toPageResponse(slice, nextCursor, messageMapper::toDto);
    }

    @Override
    public void delete(UUID id) {
        Message message = this.messageRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("삭제할 메세지가 존재하지 않습니다."));
        List<BinaryContent> attachments = message.getAttachments();
        this.binaryContentRepository.deleteAll(attachments);
        this.messageRepository.delete(message);
    }
}
