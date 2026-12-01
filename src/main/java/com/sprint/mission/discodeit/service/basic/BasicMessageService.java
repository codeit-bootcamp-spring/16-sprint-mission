package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BasicMessageService implements MessageService {
    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;

    @Override
    public Message create(MessageDto.Request request, List<BinaryContentDto.Request> attachments) {
        Channel channel = channelRepository.findById(request.getChannelId())
                .orElseThrow(() -> new NoSuchElementException("해당 id의 채널이 없음"));
        User author = userRepository.findById(request.getAuthorId())
                .orElseThrow(() -> new NoSuchElementException("해당 id의 유저가 없음"));

        Message message = new Message();
        message.setContent(request.getContent());
        message.setChannel(channel);
        message.setAuthor(author);

        // 첨부파일이 없으면 빈 리스트
        Optional.ofNullable(attachments)
                .orElse(List.of())
                .stream()
                .map(this::createBinaryContent)
                .map(binaryContentRepository::save)
                .forEach(message.getAttachments()::add);

        return messageRepository.save(message);
    }

    @Override
    public Message find(UUID messageId) {
        return messageRepository.findById(messageId)
                .orElseThrow(() -> new NoSuchElementException("해당 id의 메시지를 찾을 수 없음"));
    }

    @Override
    public List<Message> findAllByChannelId(UUID channelId) {
        if (!channelRepository.existsById(channelId)) {
            throw new NoSuchElementException("해당 id의 채널이 없음");
        }
        return messageRepository.findAllByChannelIdOrderByCreatedAtAsc(channelId);
    }

    @Override
    public Message update(UUID messageId, MessageDto.Request request) {
        Message message = find(messageId);
        message.update(request.getContent());
        return messageRepository.save(message);
    }

    @Override
    public void delete(UUID messageId) {
        Message message = find(messageId);
        List<BinaryContent> attachments = List.copyOf(message.getAttachments());

        // 메시지(와 message_attachments 행)를 먼저 지워야 첨부파일 삭제 시 FK 위반이 나지 않음
        messageRepository.delete(message);
        binaryContentRepository.deleteAll(attachments);
    }

    private BinaryContent createBinaryContent(BinaryContentDto.Request request) {
        return new BinaryContent(request.getFilename(),
                request.getSize(), request.getContentType(), request.getBytes());
    }
}
