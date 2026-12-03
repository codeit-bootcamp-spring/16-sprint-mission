package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicMessageService implements MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final MessageMapper messageMapper;

    @Override
    @Transactional
    public MessageDto create(MessageCreateRequest request, List<MultipartFile> attachments) {
        User author = userRepository.findById(request.authorId())
                .orElseThrow(() -> new ResourceNotFoundException("유저를 찾을 수 없음"));
        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() -> new ResourceNotFoundException("채널을 찾을 수 없음"));

        List<BinaryContent> files = new ArrayList<>();
        if (attachments != null) {
            for (MultipartFile attachment : attachments) {
                if (attachment.isEmpty()) {
                    continue;
                }

                try {
                    files.add(new BinaryContent(
                            attachment.getOriginalFilename(),
                            attachment.getContentType(),
                            attachment.getBytes()));
                } catch (IOException e) {
                    throw new UncheckedIOException("첨부파일을 읽을 수 없음", e);
                }
            }
        }

        Message message = new Message(request.content(), author, channel, files);
        return messageMapper.toDto(messageRepository.save(message));
    }

    @Override
    @Transactional(readOnly = true)
    public Message findById(UUID id) {
        return messageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("메시지를 찾을 수 없음"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MessageDto> findAllByChannelId(UUID channelId) {
        channelRepository.findById(channelId)
                .orElseThrow(() -> new ResourceNotFoundException("채널을 찾을 수 없음"));

        return messageRepository.findAllByChannel_Id(channelId).stream()
                .map(messageMapper::toDto)
                .toList();
    }

    @Override
    @Transactional
    public MessageDto update(MessageUpdateRequest request) {
        Message message = findById(request.messageId());

        UUID authorId = message.getAuthorId();
        if (authorId == null || !userRepository.existsById(authorId)) {
            throw new ResourceNotFoundException("유저를 찾을 수 없음");
        }

        channelRepository.findById(message.getChannelId())
                .orElseThrow(() -> new ResourceNotFoundException("채널을 찾을 수 없음"));

        message.update(request.newContent());
        messageRepository.flush();

        return messageMapper.toDto(message);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Message message = findById(id);
        messageRepository.delete(message);
    }
}