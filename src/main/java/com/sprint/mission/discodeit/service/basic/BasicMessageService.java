package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.dto.message.*;
import com.sprint.mission.discodeit.entity.*;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class BasicMessageService implements MessageService {
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ChannelRepository channelRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final BinaryContentStorage binaryContentStorage;
    private final MessageMapper messageMapper;
    private final PageResponseMapper pageResponseMapper;

    @Override
    @Transactional
    public MessageDto create(
            MessageCreateRequest request,
            List<MultipartFile> attachments) {
        String content = request.content();
        boolean hasContent = content != null && !content.isBlank();
        boolean hasAttachments = attachments != null && !attachments.isEmpty();

        if (!hasContent && !hasAttachments) {
            throw new IllegalArgumentException("메시지 내용이나 첨부파일을 입력해주세요.");
        }

        Channel channel = this.channelRepository.findById(request.channelId())
                .orElseThrow(() ->
                        new ChannelNotFoundException(
                                "ID가 " + request.channelId() + "인 채널을 찾을 수 없습니다."));

        User author = this.userRepository.findById(request.authorId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "ID가 " + request.authorId() + "인 사용자를 찾을 수 없습니다."
                        ));

        List<BinaryContent> newAttachments = null;

        newAttachments = createBinaryContents(attachments);

        Message message = new Message(
                hasContent ? content : "",
                channel,
                author,
                newAttachments
        );

        message = messageRepository.save(message);

        return this.messageMapper.toDto(message);
    }

    private List<BinaryContent> createBinaryContents (
            List<MultipartFile> attachments
    ) {
        if (attachments == null || attachments.isEmpty()) {
            return List.of();
        }

        List<byte[]> bytesList = attachments.stream()
                .map(a -> {
                    try {
                        return a.getBytes();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .toList();

        List<BinaryContent> binaryContents = attachments.stream()
                .map(a -> {
                    return new BinaryContent(
                            a.getOriginalFilename(),
                            a.getSize(),
                            a.getContentType()
                    );
                }).toList();

        binaryContents = this.binaryContentRepository.saveAll(binaryContents);

        for (int i = 0; i < binaryContents.size(); i++) {
            BinaryContent savedContent = binaryContents.get(i);
            this.binaryContentStorage.put(savedContent.getId(), bytesList.get(i));
        }

        return binaryContents;
    }

    @Override
    @Transactional(readOnly = true)
    public MessageDto find(UUID messageId) {
        Message message = this.findMessageEntity(messageId);

        return this.messageMapper.toDto(message);
    }

    private Message findMessageEntity(UUID messageId) {
        return this.messageRepository.findById(messageId)
                .orElseThrow(() -> new MessageNotFoundException(
                        "ID가 " + messageId + "인 메시지를 찾을 수 없습니다."
                ));
    }

    /*
    @Override
    @Transactional(readOnly = true)
    public MessageListResponse findAllByChannelId(UUID channelId) {

        if (!this.channelRepository.existsById(channelId)) {
            throw new ChannelNotFoundException(
                    "ID가 " + channelId + "인 채널을 찾을 수 없습니다."
            );
        }

        List<MessageDto> messageDtos =
                messageRepository.findAllByChannelId(channelId).stream()
                .map(this.messageMapper::toDto)
                .toList();

        return new MessageListResponse(messageDtos);
    }
     */

//    @Override
//    @Transactional(readOnly = true)
//    public PageResponse<MessageDto> findAllByChannelId(
//            UUID channelId,
//            Pageable pageable
//    ) {
//        /*
//        // Slice의 구현 클래스
//        public class SliceImpl<T> implements Slice<T> {
//            private List<T> content;
//            private Pageable pageable;
//            private boolean hasNext;
//
//            // 생성자 및 메서드 생략
//        }
//         */
//
//        // 메시지와 단일 연관 엔티티들을 함께 조회합니다.
//        /*
//        Message 객체
//        ├── id          : 로딩 완료
//        ├── content     : 로딩 완료
//        ├── channel     : 로딩 완료
//        ├── author      : 로딩 완료
//        └── attachments : 아직 로딩되지 않음
//         */
//        Slice<Message> messages =
//                this.messageRepository.findAllByChannelId(channelId, pageable);
//
//        // 조회된 메시지들의 ID를 가져옵니다.
//        List<UUID> messageIds = messages.getContent().stream()
//                .map(Message::getId)
//                .toList();
//
//        // 조회된 메시지들의 첨부파일을 일괄 로딩합니다.
//        if (!messageIds.isEmpty()) {
//            // 이미 이전 조회에서 Message 엔티티들이 영속성 컨텍스트에 등록되었기 때문에
//            // 반환값을 변수에 따로 할당할 필요가 없습니다.
//            // 즉, 이미 가져온 Message 엔티티에 부족한 객체를 채워줍니다.
//            /*
//            기존 Message 객체
//                    ├── id          : 로딩 완료
//                    ├── content     : 로딩 완료
//                    ├── channel     : 로딩 완료
//                    ├── author      : 로딩 완료
//                    └── attachments : 로딩 완료 ← 추가 로딩!
//             */
//            this.messageRepository.findAllByIdIn(messageIds);
//        }
//
//        // Message를 MessageDto로 변환합니다.
//        Slice<MessageDto> messageDtos =
//                messages.map(this.messageMapper::toDto);
//
//        return this.pageResponseMapper.fromSlice(messageDtos);
//    }

    /*
    FE에서 스크롤을 내려 다음 메시지를 요청할 때,
    마지막 메시지의 생성 시각과 ID를 각각 cursor와 cursorId로 담아 보냅니다.
     */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<MessageDto> findAllByChannelId(
            UUID channelId,
            Instant cursor,
            UUID cursorId,
            int size
    ) {
        /*
        // Slice의 구현 클래스
        public class SliceImpl<T> implements Slice<T> {
            private List<T> content;
            private Pageable pageable;
            private boolean hasNext;

            // 생성자 및 메서드 생략
        }
         */

        // 복합 커서의 유효성을 검증합니다.
        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "조회 크기는 1 이상 50 이하여야 합니다."
            );
        }
        if ((cursor == null) != (cursorId == null)) {
            throw new IllegalArgumentException(
                    "cursor와 cursorId는 함께 전달되어야합니다."
            );
        }

        // 페이지 번호는 0으로 고정합니다.
        // PageRequest.of(): Pageable 구현체인 PageRequest 객체를 생성하는 정적 팩토리 메서드
        Pageable pagable = PageRequest.of(
                0,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt", "id") // 정렬 조건
        );

        Slice<Message> messages;

        // 커서의 존재 여부에 따라, 메시지 조회 방식을 결정합니다.
        if (cursor == null) {
            messages = this.messageRepository
                    // 오프셋 페이지네이션 방식을 사용합니다.
                    .findAllByChannelId(channelId, pagable);
        } else {
            messages = this.messageRepository
                    // 커서가 존재하면, 커서 페이지네이션 방식을 사용합니다.
                    .findAllByChannelIdBeforeCursor(
                            channelId,
                            cursor,
                            cursorId,
                            // 이미 쿼리에서 정렬 조건이 명시되어있기 때문에, 졍렬 조건을 명시하지 않습니다.
                            PageRequest.of(0, size)
                    );
        }

        // 조회된 메시지들의 ID를 가져옵니다.
        List<UUID> messageIds = messages.getContent().stream()
                .map(Message::getId)
                .toList();

        // 조회된 메시지들의 첨부파일을 일괄 로딩합니다.
        if (!messageIds.isEmpty()) {
            this.messageRepository.findAllByIdIn(messageIds);
        }

        // 다음 페이지 조회를 위한 복합 커서를 생성합니다.
        // FE가 nextCursor를 받아, 다음 페이지를 요청할 때 사용합니다.
        // e.g. GET /api/messages?channelId=...&size=50&cursor=2026-12-02T09:30:00Z
        // &cursorId=a1230000-0000-4000-8000-000000000000
        String nextCursor = null; // Object nextCursor = null;

        if (messages.hasNext() && !messages.isEmpty()) {
            List<Message> content = messages.getContent();
            Message lastMessage = content.get(content.size() - 1);

//            nextCursor = Map.of(
//                    "cursor", lastMessage.getCreatedAt(),
//                    "cursorId", lastMessage.getId()
//            );
            nextCursor = lastMessage.getCreatedAt().toString()
                    + "|"
                    + lastMessage.getId().toString();
        }

        // Message 엔티티를 MessageDto로 변환합니다.
        Slice<MessageDto> messageDtos =
                messages.map(this.messageMapper::toDto);

        return this.pageResponseMapper.fromSlice(
                messageDtos, nextCursor
        );
    }

    @Override
    @Transactional
    public MessageDto update(
            UUID messageId,
            MessageUpdateRequest request,
            List<MultipartFile> attachments) {
        Message message = this.findMessageEntity(messageId);
        String newContent;

        if (request.newContent() != null &&
                !request.newContent().isBlank()) {
            newContent = request.newContent();
        } else {
            newContent = message.getContent();
        }

        List<BinaryContent> newAttachments= createBinaryContents(attachments);

        message.update(newContent, newAttachments);

        this.messageRepository.flush();

        return this.messageMapper.toDto(message);
    }

    @Override
    @Transactional
    public void delete(UUID messageId) {
        Message message = this.findMessageEntity(messageId);

        messageRepository.deleteById(messageId);
    }
}
