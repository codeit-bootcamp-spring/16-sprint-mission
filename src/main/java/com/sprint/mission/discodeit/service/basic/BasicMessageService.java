package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.exception.message.CursorTimestampRequiredException;
import com.sprint.mission.discodeit.exception.message.EmptyMessageException;
import com.sprint.mission.discodeit.exception.message.InvalidCursorPageException;
import com.sprint.mission.discodeit.exception.message.InvalidMessageSortException;
import com.sprint.mission.discodeit.exception.message.PageableRequiredException;
import com.sprint.mission.discodeit.exception.binarycontent.AttachmentReadFailedException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.DeleteMessageNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageAccessDeniedException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.ReferencedUserNotFoundException;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.request.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.cursor.MessageCursor;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import com.sprint.mission.discodeit.entity.type.ChannelType;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service // 해당 클래스를 Spring의 Service 계층 Bean으로 등록하여, Spring IoC 컨테이너가 관리하도록 한다.
@RequiredArgsConstructor // final 필드와 @NonNull 필드를 매개변수로 받는 생성자를 Lombok이 자동으로 생성하도록 한다.
public class BasicMessageService implements MessageService {

    // 메시지 및 관련 데이터를 관리하기 위한 Repository
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final BinaryContentRepository binaryContentRepository;

    // 메시지 정보의 DTO 변환을 담당하는 Mapper
    private final MessageMapper messageMapper;

    // 실제 바이너리 데이터의 저장 및 로드를 담당하는 Storage
    private final BinaryContentStorage binaryContentStorage;

    // 메시지 생성 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public MessageDto createMessage(
            MessageCreateRequest request,
            List<MultipartFile> attachments) {

        // 1. 메시지 작성자가 실제로 존재하는지 확인한다.
        User author = userRepository.findById(request.authorId())
                .orElseThrow(() -> {
                    log.debug("메시지 생성 거절: 찾을 수 없는 작성자, authorId={}", request.authorId());
                    return new ReferencedUserNotFoundException(request.authorId());
                });

        // 2. 메시지가 작성될 채널이 존재하는지 확인한다.
        Channel channel = channelRepository.findById(request.channelId())
                .orElseThrow(() -> {
                    log.debug("메시지 생성 거절: 찾을 수 없는 채널, channelId={}", request.channelId());
                    return new ChannelNotFoundException(request.channelId());
                });

        // 3. PRIVATE 채널에서는 작성자와 채널에 대응하는 ReadStatus로 참여 여부를 확인한다.
        // 권한이 없으면 첨부파일을 읽거나 저장하기 전에 요청을 거절한다.
        if (channel.getType() == ChannelType.PRIVATE
                && readStatusRepository.findByUser_IdAndChannel_Id(
                author.getId(), channel.getId()).isEmpty()) {

            log.warn("메시지 생성 거절: 비공개 채널 미참여, channelId={}, authorId={}",
                    channel.getId(), author.getId());
            throw new MessageAccessDeniedException(request.channelId());
        }

        // 4. 첨부파일의 BinaryContent 엔티티 목록을 생성한다.
        List<BinaryContent> binaryContents = new ArrayList<>();

        // 5. 첨부파일의 메타 정보와 실제 바이너리 데이터를 저장한다.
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

        // 6. 비어 있는 첨부파일을 제외한 뒤 본문과 실제 저장된 파일이 모두 없으면 생성을 거절한다.
        if ((request.content() == null || request.content().isBlank())
                && binaryContents.isEmpty()) {

            log.debug("메시지 생성 거절: 본문과 첨부파일 모두 없음, channelId={}", channel.getId());
            throw new EmptyMessageException();
        }

        // 7. 작성자, 채널, 첨부파일 객체를 전달하여 메시지를 생성한다.
        Message message = new Message(
                request.content() == null ? "" : request.content(),
                author,
                channel,
                binaryContents
        );

        // 8. 메시지와 저장된 첨부파일 간의 연관 관계를 저장한다.
        Message savedMessage = messageRepository.save(message);

        // 9. Mapper를 통해 저장된 메시지를 DTO로 변환하여 반환한다.
        MessageDto result = messageMapper.toDto(savedMessage);
        log.info("메시지 생성 처리 완료: messageId={}, channelId={}, attachmentCount={}",
                result.id(), channel.getId(), binaryContents.size());
        return result;
    }

    // 첨부파일의 메타 정보와 실제 바이너리 데이터를 각각 저장한다.
    private BinaryContent createBinaryContent(MultipartFile file) {

        try {
            // 1. 첨부파일의 실제 바이너리 데이터를 읽는다.
            byte[] bytes = file.getBytes();

            // 2. 파일의 메타 정보만 가진 BinaryContent 엔티티를 생성한다.
            BinaryContent binaryContent = new BinaryContent(
                    file.getOriginalFilename(),
                    file.getContentType(),
                    file.getSize()
            );

            // 3. 첨부파일의 메타 정보를 데이터베이스에 저장한다.
            BinaryContent savedBinaryContent =
                    binaryContentRepository.save(binaryContent);

            // 4. 파일 저장 전에 업로드 대상의 ID와 크기를 기록한다.
            log.debug("파일 업로드 처리: binaryContentId={}, size={}",
                    savedBinaryContent.getId(), file.getSize());

            // 5. 저장된 BinaryContent의 ID를 키로 사용하여
            // 실제 바이너리 데이터를 별도의 저장소에 저장한다.
            binaryContentStorage.put(
                    savedBinaryContent.getId(),
                    bytes
            );

            // 6. 저장된 BinaryContent 엔티티를 반환한다.
            return savedBinaryContent;

        } catch (IOException ioException) {
            // 요청 파일 읽기 실패와 저장소 쓰기 실패를 구분하고 원인 예외를 보존한다.
            throw new AttachmentReadFailedException(ioException);
        }
    }

    // 메시지 단건 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public MessageDto readMessage(UUID id) {

        // ID에 해당하는 메시지를 조회한다.
        Message message = messageRepository.findById(id)
                .orElseThrow(() ->
                        new MessageNotFoundException(id));

        // 조회한 메시지를 Mapper를 통해 DTO로 변환하여 반환한다.
        return messageMapper.toDto(message);
    }

    // 전체 메시지 목록 조회를 읽기 전용 트랜잭션으로 관리한다.
    @Transactional(readOnly = true)
    @Override
    public List<MessageDto> readAllMessage() {

        // 전체 메시지를 생성 시각 기준 오름차순으로 정렬하여 조회한다.
        // Mapper를 통해 조회한 메시지를 DTO 목록으로 변환한다.
        return messageRepository
                .findAll(Sort.by(Sort.Direction.ASC, "createdAt"))
                .stream()
                .map(messageMapper::toDto)
                .collect(Collectors.toList());
    }

    // 특정 채널의 메시지 목록을 읽기 전용 트랜잭션으로 조회한다.
    @Transactional(readOnly = true)
    @Override
    public Slice<MessageDto> findAllByChannelId(
            UUID channelId, MessageCursor cursor, Pageable pageable) {

        // 1. 조회 대상 채널이 존재하는지 확인한다.
        if (!channelRepository.existsById(channelId)) {
            throw new ChannelNotFoundException(channelId);
        }

        // 2. 페이징 정보가 존재하는지 확인한다.
        if (pageable == null || pageable.isUnpaged()) {
            throw new PageableRequiredException();
        }

        // 3. 커서 정보의 유효성을 검사한다.
        // API v1.2의 날짜형 커서를 지원하므로 메시지 ID는 선택 사항이다.
        if (cursor != null && cursor.createdAt() == null) {
            throw new CursorTimestampRequiredException();
        }

        // 4. 커서가 이미 조회 시작점을 정하므로 페이지 번호는 0만 허용한다.
        // 추가로 오프셋을 적용하면 커서 바로 다음 메시지를 건너뛸 수 있다.
        if (cursor != null && pageable.getPageNumber() != 0) {
            throw new InvalidCursorPageException();
        }

        // 5. 생성 시각과 메시지 ID를 기준으로 내림차순 정렬한다.
        // 생성 시각이 동일한 메시지의 정렬 순서를 일관되게 유지한다.
        Sort defaultSort = Sort.by(
                Sort.Direction.DESC, "createdAt", "id"
        );

        Sort requestedSort = pageable.getSort();

        // 현재 커서 조회 조건과 일치하지 않는 정렬 방식은 제한한다.
        if (requestedSort.isSorted()
                && !requestedSort.equals(
                Sort.by(Sort.Direction.DESC, "createdAt"))
                && !requestedSort.equals(defaultSort)) {

            throw new InvalidMessageSortException();
        }

        // 6. 요청한 페이지 번호와 크기를 반영하여 페이징 정보를 생성한다.
        Pageable messagePageable = PageRequest.of(
                pageable.getPageNumber(),
                pageable.getPageSize(),
                defaultSort
        );

        // 7. 커서의 존재 여부 및 종류에 따라 메시지 조회 방식을 구분한다.
        Slice<Message> messageSlice;

        if (cursor == null) {

            // 커서가 없는 경우 요청한 페이지부터 메시지를 조회한다.
            messageSlice = messageRepository.findAllByChannel_Id(
                    channelId,
                    messagePageable
            );

        } else if (cursor.id() == null) {

            // 날짜형 커서는 이전 페이지의 마지막 생성 시각보다 오래된 메시지만 조회한다.
            messageSlice =
                    messageRepository.findAllByChannel_IdAndCreatedAtLessThan(
                            channelId,
                            cursor.createdAt(),
                            messagePageable
                    );

        } else {

            // 복합 커서는 생성 시각이 같아도 마지막 ID 다음부터 이어서 조회할 수 있다.
            messageSlice = messageRepository.findAllByChannelIdWithCursor(
                    channelId,
                    cursor.createdAt(),
                    cursor.id(),
                    messagePageable
            );
        }

        // 8. 최초 조회와 날짜형 커서 조회에서는 마지막 생성 시각의 메시지를 한 페이지에 모은다.
        // 같은 시각의 메시지를 남겨 두면 다음 날짜형 요청에서 누락된다.
        if (pageable.getPageNumber() == 0 && (cursor == null || cursor.id() == null)
                && messageSlice.hasNext()) {
            messageSlice = includeBoundaryMessages(channelId, messageSlice);
        }

        // 9. 최종 메시지 순서와 다음 페이지 존재 여부를 유지하며 DTO로 변환한다.
        return messageSlice.map(messageMapper::toDto);
    }

    // 마지막 메시지와 생성 시각이 같은 나머지 메시지를 추가하므로 응답 건수는 요청한 size를 초과할 수 있다.
    private Slice<Message> includeBoundaryMessages(UUID channelId, Slice<Message> page) {
        List<Message> messages = new ArrayList<>(page.getContent());
        Pageable batch = PageRequest.of(0, 100, page.getSort());

        // 같은 시각의 메시지가 100건을 넘어도 마지막으로 추가한 메시지의 복합 커서로 이어 읽는다.
        while (true) {
            Message last = messages.get(messages.size() - 1);
            Slice<Message> remaining = messageRepository.findAllByChannelIdWithCursor(
                    channelId, last.getCreatedAt(), last.getId(), batch);

            for (Message message : remaining) {
                // 내림차순이므로 시각이 처음 달라진 메시지부터 다음 페이지에 남긴다.
                if (!message.getCreatedAt().equals(last.getCreatedAt())) {
                    return new SliceImpl<>(messages, page.getPageable(), true);
                }
                messages.add(message);
            }
            // 남은 메시지를 모두 현재 페이지에 포함했으므로 다음 페이지가 없다.
            if (!remaining.hasNext()) {
                return new SliceImpl<>(messages, page.getPageable(), false);
            }
        }
    }

    // 메시지 수정 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public MessageDto updateMessage(
            UUID messageId, MessageUpdateRequest request) {

        // 1. 수정 대상 메시지를 조회한다.
        Message targetMessage = messageRepository.findById(messageId)
                .orElseThrow(() -> {
                    log.debug("메시지 수정 거절: 찾을 수 없는 메시지, messageId={}", messageId);
                    return new MessageNotFoundException(messageId);
                });

        // 2. 기존 메시지 내용과 동일하다면 기존 정보를 반환한다.
        if (Objects.equals(
                targetMessage.getContent(), request.newContent())) {

            log.debug("메시지 수정 생략: 변경 사항 없음, messageId={}", messageId);
            return messageMapper.toDto(targetMessage);
        }

        // 3. 영속 상태의 메시지 엔티티 내용을 변경한다.
        targetMessage.changeContent(request.newContent());

        // 4. 변경 감지를 통해 수정 사항을 데이터베이스에 반영한다.
        // 수정 시각(updatedAt)이 갱신된 후 DTO로 변환하기 위해 flush한다.
        messageRepository.flush();

        // 5. Mapper를 통해 수정된 메시지를 DTO로 변환하여 반환한다.
        MessageDto result = messageMapper.toDto(targetMessage);
        log.info("메시지 수정 처리 완료: messageId={}", result.id());
        return result;
    }

    // 메시지 삭제 작업을 하나의 트랜잭션으로 관리한다.
    @Transactional
    @Override
    public void deleteMessage(UUID id) {

        // 1. 삭제 대상 메시지를 조회한다.
        Message targetMessage = messageRepository.findById(id)
                .orElseThrow(() -> {
                    log.debug("메시지 삭제 거절: 찾을 수 없는 메시지, messageId={}", id);
                    return new DeleteMessageNotFoundException(id);
                });

        // 2. 조회한 메시지 엔티티를 삭제한다.
        // 영속성 전이를 통해 연결된 첨부파일의 메타 정보도 함께 삭제된다.
        // EntityListener는 커밋이 성공한 뒤에만 실제 첨부파일 삭제를 시도한다.
        messageRepository.delete(targetMessage);

        // 이 로그는 메시지의 DB 삭제가 커밋됐음을 뜻한다. 파일 삭제 결과는 EntityListener가 따로 기록한다.
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                log.info("메시지 삭제 처리 완료: messageId={}", id);
            }
        });
    }
}
