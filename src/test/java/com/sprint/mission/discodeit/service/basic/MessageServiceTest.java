package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.BinaryContentDto;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.binarycontent.BinaryContentStorageException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class MessageServiceTest {

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BinaryContentRepository binaryContentRepository;

    @Mock
    private BinaryContentStorage binaryContentStorage;

    @Mock
    private MessageMapper mapper;

    @InjectMocks
    private BasicMessageService messageService;

    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final MessageDto.CreateRequest createRequest =
            new MessageDto.CreateRequest("안녕하세요", channelId, authorId);
    private final BinaryContentDto.Request image =
            new BinaryContentDto.Request("a.png", "image/png", new byte[]{1}, 1L);
    private final BinaryContentDto.Request text =
            new BinaryContentDto.Request("b.txt", "text/plain", new byte[]{2, 3}, 2L);

    @Test
    @DisplayName("첨부파일이 있을 경우 파일 정보와 내용을 저장하고 메시지 생성 성공")
    void create_with_attachments_success_test() {
        // given
        Channel channel = new Channel();
        User author = new User();
        MessageDto.Response response = createResponse();
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(userRepository.findById(authorId)).thenReturn(Optional.of(author));
        givenBinaryContentIdIssuedOnSave();
        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toDto(any(Message.class))).thenReturn(response);

        // when
        MessageDto.Response result = messageService.create(createRequest, List.of(image, text));

        // then
        assertSame(response, result);

        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository).save(messageCaptor.capture());
        Message savedMessage = messageCaptor.getValue();
        assertEquals("안녕하세요", savedMessage.getContent());
        assertSame(channel, savedMessage.getChannel());
        assertSame(author, savedMessage.getAuthor());
        assertEquals(2, savedMessage.getAttachments().size());
        assertAttachmentStored(image, savedMessage.getAttachments().get(0));
        assertAttachmentStored(text, savedMessage.getAttachments().get(1));
    }

    @Test
    @DisplayName("첨부파일이 없을 경우 메시지만 저장하고 생성 성공")
    void create_without_attachments_success_test() {
        // given
        MessageDto.Response response = createResponse();
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(new Channel()));
        when(userRepository.findById(authorId)).thenReturn(Optional.of(new User()));
        when(messageRepository.save(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toDto(any(Message.class))).thenReturn(response);

        // when
        MessageDto.Response result = messageService.create(createRequest, null);

        // then
        assertSame(response, result);
        verifyNoInteractions(binaryContentRepository, binaryContentStorage);
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 메시지 생성 실패")
    void create_channel_not_found_fail_test() {
        // given
        when(channelRepository.findById(channelId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(ChannelNotFoundException.class,
                () -> messageService.create(createRequest, List.of(image)));
        verifyNoInteractions(binaryContentRepository, binaryContentStorage, messageRepository);
    }

    @Test
    @DisplayName("해당 id의 작성자가 존재하지 않을 경우 메시지 생성 실패")
    void create_author_not_found_fail_test() {
        // given
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(new Channel()));
        when(userRepository.findById(authorId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(UserNotFoundException.class,
                () -> messageService.create(createRequest, List.of(image)));
        verifyNoInteractions(binaryContentRepository, binaryContentStorage, messageRepository);
    }

    @Test
    @DisplayName("첨부파일 내용을 저장하지 못할 경우 메시지 생성 실패")
    void create_storage_fail_test() {
        // given
        BinaryContentStorageException storageException = mock(BinaryContentStorageException.class);
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(new Channel()));
        when(userRepository.findById(authorId)).thenReturn(Optional.of(new User()));
        givenBinaryContentIdIssuedOnSave();
        when(binaryContentStorage.put(any(), any())).thenThrow(storageException);

        // when, then
        assertSame(storageException, assertThrows(BinaryContentStorageException.class,
                () -> messageService.create(createRequest, List.of(image))));
        verifyNoInteractions(messageRepository);
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재할 경우 단건 조회 성공")
    void find_success_test() {
        // given
        Message message = createMessage();
        when(messageRepository.findById(message.getId())).thenReturn(Optional.of(message));

        // when, then
        assertSame(message, messageService.find(message.getId()));
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재하지 않을 경우 단건 조회 실패")
    void find_message_not_found_fail_test() {
        // given
        UUID messageId = UUID.randomUUID();
        when(messageRepository.findById(messageId)).thenReturn(Optional.empty());

        // when
        MessageNotFoundException exception = assertThrows(MessageNotFoundException.class,
                () -> messageService.find(messageId));

        // then
        assertEquals(messageId, exception.getDetails().get("messageId"));
    }

    @Test
    @DisplayName("커서가 없을 경우 최신 메시지부터 목록 조회 성공")
    void find_messages_without_cursor_success_test() {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        Message newer = createMessage();
        Message older = createMessage();
        MessageDto.Response newerResponse = createResponse();
        MessageDto.Response olderResponse = createResponse();
        when(channelRepository.existsById(channelId)).thenReturn(true);
        when(messageRepository.findAllByChannelIdOrderByCreatedAtDesc(channelId, pageable))
                .thenReturn(new SliceImpl<>(List.of(newer, older), pageable, true));
        when(mapper.toDto(newer)).thenReturn(newerResponse);
        when(mapper.toDto(older)).thenReturn(olderResponse);

        // when
        Slice<MessageDto.Response> result = messageService.findMessagesByCursor(channelId, null, pageable);

        // then
        assertEquals(List.of(newerResponse, olderResponse), result.getContent());
        assertTrue(result.hasNext());
    }

    @Test
    @DisplayName("커서가 있을 경우 커서 이전 메시지 목록 조회 성공")
    void find_messages_with_cursor_success_test() {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        Instant cursor = Instant.parse("2026-01-01T00:00:00Z");
        Message message = createMessage();
        MessageDto.Response response = createResponse();
        when(channelRepository.existsById(channelId)).thenReturn(true);
        when(messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(channelId, cursor, pageable))
                .thenReturn(new SliceImpl<>(List.of(message), pageable, false));
        when(mapper.toDto(message)).thenReturn(response);

        // when
        Slice<MessageDto.Response> result = messageService.findMessagesByCursor(channelId, cursor, pageable);

        // then
        assertEquals(List.of(response), result.getContent());
        assertFalse(result.hasNext());
    }

    @Test
    @DisplayName("해당 id의 채널이 존재하지 않을 경우 메시지 목록 조회 실패")
    void find_messages_channel_not_found_fail_test() {
        // given
        when(channelRepository.existsById(channelId)).thenReturn(false);

        // when, then
        assertThrows(ChannelNotFoundException.class,
                () -> messageService.findMessagesByCursor(channelId, null, PageRequest.of(0, 2)));
        verifyNoInteractions(messageRepository);
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재할 경우 수정 성공")
    void update_success_test() {
        // given
        Message message = createMessage();
        MessageDto.Response response = createResponse();
        when(messageRepository.findById(message.getId())).thenReturn(Optional.of(message));
        // save()로 바꾸면 응답의 updatedAt이 수정 전 값으로 나가므로 saveAndFlush()만 준비한다
        when(messageRepository.saveAndFlush(message)).thenReturn(message);
        when(mapper.toDto(message)).thenReturn(response);

        // when
        MessageDto.Response result = messageService.update(message.getId(),
                new MessageDto.UpdateRequest("새 내용"));

        // then
        assertSame(response, result);
        assertEquals("새 내용", message.getContent());
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재하지 않을 경우 수정 실패")
    void update_message_not_found_fail_test() {
        // given
        UUID messageId = UUID.randomUUID();
        when(messageRepository.findById(messageId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(MessageNotFoundException.class,
                () -> messageService.update(messageId, new MessageDto.UpdateRequest("새 내용")));
        verify(messageRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재할 경우 삭제 성공")
    void delete_success_test() {
        // given
        Message message = createMessage();
        when(messageRepository.findById(message.getId())).thenReturn(Optional.of(message));

        // when
        messageService.delete(message.getId());

        // then
        verify(messageRepository).delete(message);
    }

    @Test
    @DisplayName("해당 id의 메시지가 존재하지 않을 경우 삭제 실패")
    void delete_message_not_found_fail_test() {
        // given
        UUID messageId = UUID.randomUUID();
        when(messageRepository.findById(messageId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(MessageNotFoundException.class, () -> messageService.delete(messageId));
        verify(messageRepository, never()).delete(any());
    }

    // 서비스가 만든 파일 정보에 DB처럼 ID를 발급한다
    private void givenBinaryContentIdIssuedOnSave() {
        when(binaryContentRepository.save(any(BinaryContent.class))).thenAnswer(invocation -> {
            BinaryContent binaryContent = invocation.getArgument(0);
            ReflectionTestUtils.setField(binaryContent, "id", UUID.randomUUID());
            return binaryContent;
        });
    }

    private void assertAttachmentStored(BinaryContentDto.Request request, BinaryContent attachment) {
        assertEquals(request.getFilename(), attachment.getFileName());
        assertEquals(request.getContentType(), attachment.getContentType());
        assertEquals(request.getSize(), attachment.getSize());
        verify(binaryContentStorage).put(attachment.getId(), request.getBytes());
    }

    private Message createMessage() {
        Message message = new Message();
        ReflectionTestUtils.setField(message, "id", UUID.randomUUID());
        message.setContent("기존 내용");
        return message;
    }

    private MessageDto.Response createResponse() {
        return new MessageDto.Response(UUID.randomUUID(), null, null, null, channelId, null, List.of());
    }
}
