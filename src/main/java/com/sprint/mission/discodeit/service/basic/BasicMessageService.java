package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicMessageService implements MessageService {
    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;
    private final MessageMapper messageMapper;

    @Override
    @Transactional
    public MessageDto.Response create(MessageDto.CreateRequest request, List<BinaryContentDto.Request> attachments) {
        log.debug("메시지 생성 시작: channelId={}, authorId={}", request.getChannelId(), request.getAuthorId());
        // 채널 조회
        Channel channel = channelRepository.findById(request.getChannelId())
                .orElseThrow(() -> new ChannelNotFoundException(Map.of("channelId", request.getChannelId())));
        User author = userRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new UserNotFoundException(Map.of("userId", request.getAuthorId())));

        Message message = new Message();
        message.setContent(request.getContent());
        message.setChannel(channel);
        message.setAuthor(author);

        Optional.ofNullable(attachments)
                .orElse(List.of())
                .stream()
                .map(this::saveAttachments)
                .forEach(message.getAttachments()::add);

        Message savedMessage = messageRepository.save(message);
        MessageDto.Response response = messageMapper.toDto(savedMessage);
        log.info("메시지 생성 완료: messageId={}, channelId={}, authorId={}, attachmentCount={}",
                savedMessage.getId(), channel.getId(), author.getId(), savedMessage.getAttachments().size());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public Message find(UUID messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new MessageNotFoundException(Map.of("messageId", messageId)));
        log.debug("메시지 조회 완료: messageId={}", messageId);
        return message;
    }

    @Override
    @Transactional
    public MessageDto.Response update(UUID messageId, MessageDto.UpdateRequest request) {
        log.debug("메시지 업데이트 시작: messageId={}", messageId);
        Message message = find(messageId);
        message.update(request.getNewContent());
        Message updatedMessage = messageRepository.saveAndFlush(message); // updatedAt은 flush 시점에 채워지므로 변환 전에 반영
        MessageDto.Response response = messageMapper.toDto(updatedMessage);
        log.info("메시지 업데이트 완료: messageId={}", messageId);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public Slice<MessageDto.Response> findMessagesByCursor(UUID channelId, Instant cursor, Pageable pageable) {
        if (!channelRepository.existsById(channelId)) {
            throw new ChannelNotFoundException(Map.of("channelId", channelId));
        }
        Slice<Message> messages;
        if (cursor == null) {
            messages = messageRepository.findAllByChannelIdOrderByCreatedAtDesc(channelId, pageable);
        } else {
            messages = messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(channelId, cursor, pageable);
        }
        log.debug("메시지 목록 조회 완료: channelId={}, cursor={}, messageCount={}, hasNext={}",
                channelId, cursor, messages.getNumberOfElements(), messages.hasNext());
        return messages.map(messageMapper::toDto);
    }

    @Override
    @Transactional
    public void delete(UUID messageId) {
        log.debug("메시지 삭제 시작: messageId={}", messageId);
        messageRepository.delete(find(messageId));
        log.info("메시지 삭제 완료: messageId={}", messageId);
    }

    private BinaryContent saveAttachments(BinaryContentDto.Request content) {
        BinaryContent saved = binaryContentRepository
                .save(new BinaryContent(content.getFilename(), content.getSize(), content.getContentType()));
        binaryContentStorage.put(saved.getId(), content.getBytes());
        return saved;
    }
}
