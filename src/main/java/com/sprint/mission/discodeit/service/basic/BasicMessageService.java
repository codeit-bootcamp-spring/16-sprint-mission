package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.request.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.dto.response.binarycontent.BinaryContentDto;
import com.sprint.mission.discodeit.dto.response.message.MessageDto;
import com.sprint.mission.discodeit.dto.response.user.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.mapper.UserMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.MessageService;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional
public class BasicMessageService implements MessageService {

    private static final int PAGE_SIZE = 50;

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final BinaryContentService binaryContentService;
    private final PageResponseMapper pageResponseMapper;
    private final BinaryContentMapper binaryContentMapper;
    private final UserMapper userMapper;

    @Override
    public MessageDto create(MessageCreateRequest request) {
        return create(request, List.of());
    }

    @Override
    public MessageDto create(
            MessageCreateRequest request,
            List<MultipartFile> attachments
    ) {
        if (request == null) {
            throw new IllegalArgumentException("메시지 생성 정보는 필수입니다.");
        }

        if (request.content() == null || request.content().isBlank()) {
            throw new IllegalArgumentException("메시지 내용은 필수입니다.");
        }

        if (request.authorId() == null) {
            throw new IllegalArgumentException("작성자 ID는 필수입니다.");
        }

        if (request.channelId() == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        User author = userRepository.findById(request.authorId())
                .orElseThrow(() ->
                        new UserNotFoundException("사용자를 찾을 수 없습니다.")
                );

        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() ->
                        new ChannelNotFoundException("채널을 찾을 수 없습니다.")
                );

        Message message = new Message(
                request.content(),
                author,
                channel
        );

        List<MultipartFile> files = attachments == null
                ? List.of()
                : attachments;

        for (MultipartFile file : files) {
            if (file == null) {
                throw new IllegalArgumentException(
                        "첨부파일은 null일 수 없습니다."
                );
            }

            if (file.isEmpty()) {
                continue;
            }

            BinaryContentDto attachment =
                    binaryContentService.create(file);

            BinaryContent binaryContent = binaryContentService
                    .findEntityById(attachment.id())
                    .orElseThrow(() ->
                            new IllegalStateException("첨부파일을 찾을 수 없습니다.")
                    );

            message.addAttachment(binaryContent);
        }

        Message savedMessage = messageRepository.save(message);

        return toDto(savedMessage);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MessageDto> findById(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("메시지 ID는 필수입니다.");
        }

        return messageRepository.findById(id)
                .map(this::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MessageDto> findAllByChannelId(
            UUID channelId,
            int page
    ) {
        if (channelId == null) {
            throw new IllegalArgumentException("채널 ID는 필수입니다.");
        }

        if (page < 0) {
            throw new IllegalArgumentException("페이지 번호는 0 이상이어야 합니다.");
        }

        PageRequest pageRequest = PageRequest.of(
                page,
                PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        Slice<Message> messages = messageRepository.findAllByChannel_Id(
                channelId,
                pageRequest
        );

        Slice<MessageDto> messageDtos = messages.map(this::toDto);

        return pageResponseMapper.toDto(messageDtos);
    }

    @Override
    public MessageDto update(
            UUID messageId,
            MessageUpdateRequest request
    ) {
        if (messageId == null) {
            throw new IllegalArgumentException("메시지 ID는 필수입니다.");
        }

        if (request == null) {
            throw new IllegalArgumentException("메시지 수정 정보는 필수입니다.");
        }

        if (request.newContent() == null
                || request.newContent().isBlank()) {
            throw new IllegalArgumentException("메시지 내용은 필수입니다.");
        }

        Message message = messageRepository.findById(messageId)
                .orElseThrow(() ->
                        new MessageNotFoundException("메시지를 찾을 수 없습니다.")
                );

        message.update(request.newContent());

        return toDto(message);
    }

    @Override
    public void delete(UUID id) {
        if (id == null) {
            throw new IllegalArgumentException("메시지 ID는 필수입니다.");
        }

        Message message = messageRepository.findById(id)
                .orElseThrow(() ->
                        new MessageNotFoundException("메시지를 찾을 수 없습니다.")
                );

        for (BinaryContent attachment : message.getAttachments()) {
            binaryContentService.deleteStorageById(attachment.getId());
        }

        messageRepository.delete(message);
    }

    private MessageDto toDto(Message message) {
        User author = message.getAuthor();

        UserDto authorDto = author == null
                ? null
                : userMapper.toDto(
                author,
                author.getStatus() != null
                        && author.getStatus().isOnline()
        );

        List<BinaryContentDto> attachments = message.getAttachments()
                .stream()
                .map(binaryContentMapper::toDto)
                .toList();

        return new MessageDto(
                message.getId(),
                message.getCreatedAt(),
                message.getUpdatedAt(),
                message.getContent(),
                message.getChannel().getId(),
                authorDto,
                attachments
        );
    }
}