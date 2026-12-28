package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.common.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageDto;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.UserNotParticipantException;
import com.sprint.mission.discodeit.exception.message.MessageContentOrAttachmentRequiredException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.DataCleanupService;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {

    private static final int PAGE_SIZE = 10;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ReadStatusRepository readStatusRepository;

    @Mock
    private DataCleanupService dataCleanupService;

    @Mock
    private BinaryContentStorage binaryContentStorage;

    @Mock
    private MessageMapper messageMapper;

    @Mock
    private PageResponseMapper pageResponseMapper;

    @InjectMocks
    private BasicMessageService messageService;

    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final UUID messageId = UUID.randomUUID();

    private Channel channel;
    private User author;

    @BeforeEach
    void setUp() {
        channel = new Channel(
                ChannelType.PUBLIC,
                "일반 채널",
                "테스트 채널입니다."
        );

        author = new User(
                "testUser",
                "password123",
                "test@example.com"
        );
    }

    // ==================== 메시지 생성 ====================

    @Test
    @DisplayName("공개 채널에서 메시지 생성에 성공한다")
    void createMessage_success() throws IOException {
        // given
        MessageCreateRequest request = createRequest("안녕하세요!");

        Message message = createMessage(request.content());

        MessageDto expected = MessageDto.builder()
                .id(messageId)
                .channelId(channelId)
                .content(request.content())
                .attachments(List.of())
                .build();

        when(userRepository.findById(authorId))
                .thenReturn(Optional.of(author));

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.of(channel));

        when(messageRepository.save(any(Message.class)))
                .thenReturn(message);

        when(messageMapper.messageToMessageDto(message))
                .thenReturn(expected);

        // when
        MessageDto result = messageService.createMessage(
                request, List.of()
        );

        // then
        assertEquals(expected, result);

        verify(messageRepository).save(any(Message.class));
        verify(messageMapper).messageToMessageDto(message);
    }

    @Test
    @DisplayName("존재하지 않는 작성자가 메시지를 생성하면 예외가 발생한다")
    void createMessage_userNotFound() {
        // given
        MessageCreateRequest request = createRequest("안녕하세요!");

        when(userRepository.findById(authorId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                UserNotFoundException.class,
                () -> messageService.createMessage(request, List.of())
        );

        verify(messageRepository, never()).save(any(Message.class));
    }

    @Test
    @DisplayName("존재하지 않는 채널에 메시지를 생성하면 예외가 발생한다")
    void createMessage_channelNotFound() {
        // given
        MessageCreateRequest request = createRequest("안녕하세요!");

        when(userRepository.findById(authorId))
                .thenReturn(Optional.of(author));

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                ChannelNotFoundException.class,
                () -> messageService.createMessage(request, List.of())
        );

        verify(messageRepository, never()).save(any(Message.class));
    }

    @Test
    @DisplayName("비공개 채널에 참여하지 않은 사용자는 메시지를 생성할 수 없다")
    void createMessage_userNotParticipant() {
        // given
        User savedAuthor = mock(User.class);
        Channel privateChannel = mock(Channel.class);

        MessageCreateRequest request = createRequest("안녕하세요!");

        when(savedAuthor.getId()).thenReturn(authorId);
        when(privateChannel.getId()).thenReturn(channelId);
        when(privateChannel.getType()).thenReturn(ChannelType.PRIVATE);

        when(userRepository.findById(authorId))
                .thenReturn(Optional.of(savedAuthor));

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.of(privateChannel));

        when(readStatusRepository.findByUserIdAndChannelId(
                authorId, channelId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                UserNotParticipantException.class,
                () -> messageService.createMessage(request, List.of())
        );

        verify(messageRepository, never()).save(any(Message.class));
    }

    @Test
    @DisplayName("메시지 내용과 첨부 파일이 모두 없으면 예외가 발생한다")
    void createMessage_contentOrAttachmentRequired() {
        // given
        User savedAuthor = mock(User.class);
        Channel savedChannel = mock(Channel.class);

        MessageCreateRequest request = createRequest("   ");

        when(savedAuthor.getId()).thenReturn(authorId);
        when(savedChannel.getId()).thenReturn(channelId);
        when(savedChannel.getType()).thenReturn(ChannelType.PUBLIC);

        when(userRepository.findById(authorId))
                .thenReturn(Optional.of(savedAuthor));

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.of(savedChannel));

        // when & then
        assertThrows(
                MessageContentOrAttachmentRequiredException.class,
                () -> messageService.createMessage(request, List.of())
        );

        verify(messageRepository, never()).save(any(Message.class));
    }

    // ==================== 메시지 수정 ====================

    @Test
    @DisplayName("메시지 내용 수정에 성공한다")
    void updateMessage_success() {
        // given
        Message message = createMessage("기존 메시지입니다.");

        MessageUpdateRequest request = MessageUpdateRequest.builder()
                .newContent("수정된 메시지입니다.")
                .build();

        MessageDto expected = MessageDto.builder()
                .id(messageId)
                .channelId(channelId)
                .content(request.newContent())
                .build();

        when(messageRepository.findById(messageId))
                .thenReturn(Optional.of(message));

        when(messageMapper.messageToMessageDto(message))
                .thenReturn(expected);

        // when
        MessageDto result = messageService.updateMessage(
                messageId, request
        );

        // then
        assertEquals(expected, result);
        assertEquals(request.newContent(), message.getContent());

        verify(messageRepository).findById(messageId);
        verify(messageMapper).messageToMessageDto(message);
    }

    @Test
    @DisplayName("존재하지 않는 메시지를 수정하면 예외가 발생한다")
    void updateMessage_messageNotFound() {
        // given
        MessageUpdateRequest request = MessageUpdateRequest.builder()
                .newContent("수정된 메시지입니다.")
                .build();

        when(messageRepository.findById(messageId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                MessageNotFoundException.class,
                () -> messageService.updateMessage(messageId, request)
        );
    }

    // ==================== 메시지 삭제 ====================

    @Test
    @DisplayName("메시지 삭제에 성공한다")
    void deleteMessage_success() {
        // when
        messageService.deleteMessage(messageId);

        // then
        verify(dataCleanupService).deleteMessageData(messageId);
    }

    @Test
    @DisplayName("존재하지 않는 메시지를 삭제하면 예외가 발생한다")
    void deleteMessage_messageNotFound() {
        // given
        doThrow(new MessageNotFoundException(messageId))
                .when(dataCleanupService)
                .deleteMessageData(messageId);

        // when & then
        assertThrows(
                MessageNotFoundException.class,
                () -> messageService.deleteMessage(messageId)
        );

        verify(dataCleanupService).deleteMessageData(messageId);
    }

    // ==================== 채널별 메시지 조회 ====================

    @Test
    @DisplayName("커서 없이 채널의 첫 번째 메시지 페이지를 조회한다")
    void findAllMessagesByChannelId_withoutCursor_success() {
        // given
        Pageable pageable = PageRequest.of(0, PAGE_SIZE);
        Pageable expectedPageable = createExpectedPageable();

        Message message = createMessage("안녕하세요!");

        MessageDto messageDto = MessageDto.builder()
                .id(messageId)
                .channelId(channelId)
                .content(message.getContent())
                .build();

        Slice<Message> messages = new SliceImpl<>(
                List.of(message),
                expectedPageable,
                false
        );

        Slice<MessageDto> messageDtos = new SliceImpl<>(
                List.of(messageDto),
                expectedPageable,
                false
        );

        PageResponse<MessageDto> expected = createPageResponse(
                List.of(messageDto),
                null,
                false
        );

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.of(channel));

        when(messageRepository.findByChannelId(
                channelId, expectedPageable))
                .thenReturn(messages);

        when(messageMapper.messageToMessageDto(message))
                .thenReturn(messageDto);

        when(pageResponseMapper.fromSlice(messageDtos, null))
                .thenReturn(expected);

        // when
        PageResponse<MessageDto> result =
                messageService.findAllMessagesByChannelId(
                        channelId, null, pageable
                );

        // then
        assertEquals(expected, result);
        assertEquals(1, result.content().size());
        assertFalse(result.hasNext());
        assertNull(result.nextCursor());

        verify(messageRepository)
                .findByChannelId(channelId, expectedPageable);

        verify(pageResponseMapper).fromSlice(messageDtos, null);
    }

    @Test
    @DisplayName("커서를 기준으로 메시지를 조회하고 다음 커서를 반환한다")
    void findAllMessagesByChannelId_withCursor_success() {
        // given
        Instant cursor = Instant.parse("2026-12-01T10:00:00Z");
        Instant nextCursor = Instant.parse("2026-12-01T09:00:00Z");

        Pageable pageable = PageRequest.of(0, PAGE_SIZE);
        Pageable expectedPageable = createExpectedPageable();

        Message message = mock(Message.class);

        when(message.getCreatedAt()).thenReturn(nextCursor);

        MessageDto messageDto = MessageDto.builder()
                .id(messageId)
                .channelId(channelId)
                .content("이전 메시지입니다.")
                .createdAt(nextCursor)
                .build();

        Slice<Message> messages = new SliceImpl<>(
                List.of(message),
                expectedPageable,
                true
        );

        Slice<MessageDto> messageDtos = new SliceImpl<>(
                List.of(messageDto),
                expectedPageable,
                true
        );

        PageResponse<MessageDto> expected = createPageResponse(
                List.of(messageDto),
                nextCursor,
                true
        );

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.of(channel));

        when(messageRepository.findByChannelIdAndCreatedAtBefore(
                channelId, cursor, expectedPageable))
                .thenReturn(messages);

        when(messageMapper.messageToMessageDto(message))
                .thenReturn(messageDto);

        when(pageResponseMapper.fromSlice(messageDtos, nextCursor))
                .thenReturn(expected);

        // when
        PageResponse<MessageDto> result =
                messageService.findAllMessagesByChannelId(
                        channelId, cursor, pageable
                );

        // then
        assertEquals(expected, result);
        assertTrue(result.hasNext());
        assertEquals(nextCursor, result.nextCursor());

        verify(messageRepository)
                .findByChannelIdAndCreatedAtBefore(
                        channelId, cursor, expectedPageable
                );

        verify(pageResponseMapper)
                .fromSlice(messageDtos, nextCursor);
    }

    @Test
    @DisplayName("존재하지 않는 채널의 메시지를 조회하면 예외가 발생한다")
    void findAllMessagesByChannelId_channelNotFound() {
        // given
        Pageable pageable = PageRequest.of(0, PAGE_SIZE);

        when(channelRepository.findById(channelId))
                .thenReturn(Optional.empty());

        // when & then
        assertThrows(
                ChannelNotFoundException.class,
                () -> messageService.findAllMessagesByChannelId(
                        channelId, null, pageable
                )
        );
    }

    // ==================== 공통 테스트 데이터 ====================

    private MessageCreateRequest createRequest(String content) {
        return MessageCreateRequest.builder()
                .content(content)
                .channelId(channelId)
                .authorId(authorId)
                .build();
    }

    private Message createMessage(String content) {
        return new Message(
                content,
                channel,
                author,
                List.of()
        );
    }

    private Pageable createExpectedPageable() {
        return PageRequest.of(
                0,
                PAGE_SIZE,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
    }

    private PageResponse<MessageDto> createPageResponse(
            List<MessageDto> content,
            Instant nextCursor,
            boolean hasNext
    ) {
        return PageResponse.<MessageDto>builder()
                .content(content)
                .nextCursor(nextCursor)
                .size(PAGE_SIZE)
                .hasNext(hasNext)
                .totalElements(null)
                .build();
    }
}
