package com.sprint.mission.discodeit.service.file;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.request.messages.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.request.messages.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.exceptions.FileProcessingException;
import com.sprint.mission.discodeit.exceptions.ForbiddenOperationException;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.type.ChannelType;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public class FileMessageService implements MessageService {

    // Repository 의존성
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final BinaryContentRepository binaryContentRepository;

    private final UserService userService;

    // 생성자 의존성 주입
    public FileMessageService(BinaryContentRepository binaryContentRepository,
                              MessageRepository messageRepository,
                              UserRepository userRepository,
                              ChannelRepository channelRepository,
                              UserService userService) {

        this.binaryContentRepository = binaryContentRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.channelRepository = channelRepository;
        this.userService = userService;
    }

    @Override
    public MessageDto createMessage(MessageCreateRequest request,
                                    List<MultipartFile> attachments) {

        // 작성자와 채널이 실제로 존재하는지 확인한다.
        userRepository.findByUserId(request.authorId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("사용자를 찾을 수 없습니다."));

        Channel channel = channelRepository.findByChannelId(request.channelId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("채널을 찾을 수 없습니다."));

        // 비공개 채널인 경우에만 참여 여부를 확인한다.
        if (channel.getType() == ChannelType.PRIVATE
                && !channel.hasMember(request.authorId())) {

            throw new ForbiddenOperationException(
                    "비공개 채널 참여자만 메시지를 보낼 수 있습니다."
            );
        }

        // 첨부파일이 전달된 경우 BinaryContent로 변환하여 저장한다.
        List<UUID> attachmentIds = new ArrayList<>();

        if (attachments != null) {
            for (MultipartFile attachment : attachments) {

                if (attachment == null || attachment.isEmpty()) {
                    continue;
                }

                BinaryContent binaryContent = createBinaryContent(attachment);

                binaryContentRepository.save(binaryContent);
                attachmentIds.add(binaryContent.getId());
            }
        }

        // 메시지 본문과 첨부파일이 모두 없으면 예외 처리한다.
        if ((request.content() == null || request.content().isBlank())
                && attachmentIds.isEmpty()) {

            throw new IllegalArgumentException(
                    "메시지 내용 또는 첨부파일 중 하나는 필수입니다."
            );
        }

        // 메시지 생성 및 저장
        Message message = new Message(
                request.content() == null ? "" : request.content(),
                request.authorId(),
                channel.getId(),
                attachmentIds
        );

        // Repository에 메시지 저장을 요청한 후 DTO로 변환해 반환한다.
        messageRepository.save(message);
        return toDto(message);
    }

    // MultipartFile을 BinaryContent 객체로 변환한다.
    private BinaryContent createBinaryContent(MultipartFile file) {
        try {
            return new BinaryContent(
                    file.getOriginalFilename(),
                    file.getContentType(),
                    file.getSize(),
                    file.getBytes()
            );
        } catch (IOException ioException) {
            throw new FileProcessingException(
                    "첨부파일을 읽을 수 없습니다.",
                    ioException
            );
        }
    }

    @Override
    public MessageDto readMessage(UUID id) {

        // 요청받은 ID와 일치하는 메시지를 찾아 반환한다.
        Message targetMessage = messageRepository.findByMessageId(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("메시지를 찾을 수 없습니다."));

        return toDto(targetMessage);
    }

    @Override
    public List<MessageDto> readAllMessage() {

        // 전체 메시지 목록을 DTO로 변환한다.
        return messageRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<MessageDto> findAllByChannelId(UUID channelId) {

        // 채널이 실제로 존재하는지 확인한다.
        channelRepository.findByChannelId(channelId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("채널을 찾을 수 없습니다."));

        return messageRepository.findAllByChannelId(channelId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    public MessageDto updateMessage(UUID messageId, MessageUpdateRequest request) {

        // 수정 대상 메시지 조회
        Message targetMessage = messageRepository.findByMessageId(messageId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("메시지를 찾을 수 없습니다."));

        // 기존 메시지 내용과 동일한지 확인
        if (Objects.equals(targetMessage.getContent(), request.newContent())) {
            throw new IllegalArgumentException("기존 메시지 내용과 동일합니다.");
        }

        // 메시지 내용을 변경한다.
        targetMessage.changeContent(request.newContent());

        // 변경된 메시지 정보를 Repository에 저장하고 DTO로 변환하고 반환한다.
        messageRepository.save(targetMessage);
        return toDto(targetMessage);
    }

    // 전달받은 ID와 일치하는 메시지를 찾아 삭제한다.
    @Override
    public void deleteMessage(UUID id) {

        // 삭제할 메시지가 존재하는지 확인한다.
        Message targetMessage = messageRepository.findByMessageId(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("삭제할 메시지를 찾을 수 없습니다."));

        // 메시지에 연결된 첨부파일도 삭제한다.
        if (targetMessage.getAttachmentIds() != null) {
            for (UUID attachmentId : targetMessage.getAttachmentIds()) {
                binaryContentRepository.deleteById(attachmentId);
            }
        }

        // 메시지 목록에서 삭제
        messageRepository.deleteByMessageId(id);
    }

    // Message를 MessageDto로 변환한다.
    private MessageDto toDto(Message message) {
        // 작성자 정보를 UserDto로 변환한다.
        UserDto author = userService.readUser(message.getUserId());

        // 첨부파일 ID 목록을 BinaryContentDto 목록으로 변환한다.
        List<BinaryContentDto> attachments =
                binaryContentRepository.findAllByIdIn(message.getAttachmentIds())
                        .stream()
                        .map(binaryContent -> new BinaryContentDto(
                                binaryContent.getId(),
                                binaryContent.getFileName(),
                                binaryContent.getSize(),
                                binaryContent.getContentType()
                        ))
                        .toList();

        return new MessageDto(
                message.getId(),
                message.getContent(),
                author,
                message.getChannelId(),
                attachments,
                message.getCreatedAt(),
                message.getUpdatedAt()
        );
    }
}