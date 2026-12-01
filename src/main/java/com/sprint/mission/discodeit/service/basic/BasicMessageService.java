package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.UserDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exceptions.FileProcessingException;
import com.sprint.mission.discodeit.exceptions.ForbiddenOperationException;
import com.sprint.mission.discodeit.exceptions.ResourceNotFoundException;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.request.messages.MessageCreateRequest;
import com.sprint.mission.discodeit.request.messages.MessageUpdateRequest;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.UserService;
import com.sprint.mission.discodeit.type.ChannelType;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

@Service // 해당 클래스를 Spring의 Service 계층 Bean으로 등록하여, Spring IoC 컨테이너가 관리하도록 한다.
@RequiredArgsConstructor // final 필드와 @NonNull 필드를 매개변수로 받는 생성자를 Lombok이 자동으로 생성하도록 한다.
public class BasicMessageService implements MessageService {

    // 메시지 및 관련 데이터를 관리하기 위한 Repository
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;

    // 메시지 작성자의 정보를 UserDto로 조회하기 위한 서비스
    private final UserService userService;

    // 메시지 생성 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public MessageDto createMessage(
            MessageCreateRequest request,
            List<MultipartFile> attachments) {

        // 1. 메시지 작성자가 실제로 존재하는지 확인한다.
        User author = userRepository.findById(request.authorId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "사용자를 찾을 수 없습니다."));

        // 2. 메시지가 작성될 채널이 존재하는지 확인한다.
        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "채널을 찾을 수 없습니다."));

        // 3. PRIVATE 채널은 참여자만 메시지를 보낼 수 있도록 제한한다.
        if (channel.getType() == ChannelType.PRIVATE
                && readStatusRepository.findByUser_IdAndChannel_Id(
                author.getId(), channel.getId()).isEmpty()) {

            throw new ForbiddenOperationException(
                    "비공개 채널 참여자만 메시지를 보낼 수 있습니다.");
        }

        // 4. 첨부파일을 저장할 BinaryContent 객체 목록을 생성한다.
        List<BinaryContent> binaryContents = new ArrayList<>();

        // 5. 전달받은 첨부파일을 BinaryContent 객체로 변환한다.
        if (attachments != null) {

            for (MultipartFile attachment : attachments) {

                // 비어 있는 첨부파일은 제외한다.
                if (attachment == null || attachment.isEmpty()) {
                    continue;
                }

                BinaryContent binaryContent =
                        createBinaryContent(attachment);

                binaryContents.add(binaryContent);
            }
        }

        // 6. 메시지 본문과 첨부파일이 모두 없는 경우 예외를 발생시킨다.
        if ((request.content() == null || request.content().isBlank())
                && binaryContents.isEmpty()) {

            throw new IllegalArgumentException(
                    "메시지 내용 또는 첨부파일 중 하나는 필수입니다.");
        }

        // 7. 작성자, 채널, 첨부파일 객체를 전달하여 메시지를 생성한다.
        Message message = new Message(
                request.content() == null ? "" : request.content(),
                author,
                channel,
                binaryContents
        );

        // 8. 메시지를 저장한다.
        // 영속성 전이를 통해 첨부파일도 함께 저장된다.
        Message savedMessage = messageRepository.save(message);

        // 9. 저장된 메시지를 DTO로 변환하여 반환한다.
        return toDto(savedMessage);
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

    // 메시지 단건 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public MessageDto readMessage(UUID id) {

        // ID에 해당하는 메시지를 조회한다.
        Message message = messageRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "메시지를 찾을 수 없습니다."));

        // 조회한 메시지를 DTO로 변환하여 반환한다.
        return toDto(message);
    }

    // 전체 메시지 목록 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public List<MessageDto> readAllMessage() {

        // 전체 메시지를 조회하고 생성 시각 기준 오름차순으로 정렬한다.
        return messageRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Message::getCreatedAt))
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    // 특정 채널의 메시지 목록을 읽기 전용 트랜잭션으로 조회한다.
    @Transactional(readOnly = true)
    @Override
    public List<MessageDto> findAllByChannelId(UUID channelId) {

        // 1. 조회 대상 채널이 존재하는지 확인한다.
        channelRepository.findById(channelId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "채널을 찾을 수 없습니다."));

        // 2. 채널의 메시지를 조회하고 생성 시각 기준으로 정렬한다.
        // 3. 조회한 메시지를 DTO 목록으로 변환하여 반환한다.
        return messageRepository.findAllByChannel_Id(channelId)
                .stream()
                .sorted(Comparator.comparing(Message::getCreatedAt))
                .map(this::toDto)
                .toList();
    }

    // 메시지 수정 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public MessageDto updateMessage(
            UUID messageId, MessageUpdateRequest request) {

        // 1. 수정 대상 메시지를 조회한다.
        Message targetMessage = messageRepository.findById(messageId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "메시지를 찾을 수 없습니다."));

        // 2. 기존 메시지 내용과 동일하다면 기존 정보를 반환한다.
        if (Objects.equals(
                targetMessage.getContent(), request.newContent())) {

            return toDto(targetMessage);
        }

        // 3. 영속 상태의 메시지 엔티티 내용을 변경한다.
        targetMessage.changeContent(request.newContent());

        // 4. 변경 감지를 통해 수정 사항을 데이터베이스에 반영한다.
        // 수정 시각(updatedAt)이 갱신된 후 DTO로 변환하기 위해 flush한다.
        messageRepository.flush();

        // 5. 수정된 메시지를 DTO로 변환하여 반환한다.
        return toDto(targetMessage);
    }

    // 메시지 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void deleteMessage(UUID id) {

        // 1. 삭제 대상 메시지를 조회한다.
        Message targetMessage = messageRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "삭제할 메시지를 찾을 수 없습니다."));

        // 2. 조회한 메시지 엔티티를 삭제한다.
        // 영속성 전이를 통해 연결된 첨부파일도 함께 삭제된다.
        messageRepository.delete(targetMessage);
    }

    // Message를 MessageDto로 변환한다.
    private MessageDto toDto(Message message) {

        // 1. 메시지 작성자 객체를 가져온다.
        User authorEntity = message.getAuthor();

        // 2. 작성자가 존재하는 경우 UserDto로 변환한다.
        // 작성자가 삭제된 메시지는 작성자 정보를 null로 반환한다.
        UserDto author = authorEntity != null
                ? userService.readUser(authorEntity.getId())
                : null;

        // 3. 연관관계가 설정된 첨부파일을 BinaryContentDto로 변환한다.
        List<BinaryContentDto> attachments =
                message.getAttachments()
                        .stream()
                        .map(binaryContent -> new BinaryContentDto(
                                binaryContent.getId(),
                                binaryContent.getFileName(),
                                binaryContent.getSize(),
                                binaryContent.getContentType(),
                                binaryContent.getBytes()
                        ))
                        .toList();

        // 4. 메시지 정보를 DTO로 변환하여 반환한다.
        return new MessageDto(
                message.getId(),
                message.getCreatedAt(),
                message.getUpdatedAt(),
                message.getContent(),
                message.getChannel().getId(),
                author,
                attachments
        );
    }
}