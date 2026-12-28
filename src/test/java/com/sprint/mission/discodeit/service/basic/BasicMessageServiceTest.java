package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.data.BinaryContentDto;
import com.sprint.mission.discodeit.dto.data.MessageDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.BinaryContentCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.response.PageResponse;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.storage.BinaryContentStorage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {

    @Mock
    MessageRepository messageRepository;
    @Mock
    ChannelRepository channelRepository;
    @Mock
    UserRepository userRepository;
    @Mock
    MessageMapper messageMapper;
    @Mock
    BinaryContentStorage binaryContentStorage;
    @Mock
    BinaryContentRepository binaryContentRepository;
    @Spy
    PageResponseMapper pageResponseMapper = Mappers.getMapper(PageResponseMapper.class);

    @InjectMocks
    BasicMessageService messageService;

    @Test
    @DisplayName("메세지 생성 성공 테스트")
    void createMessageSuccess() {
        // given
        UUID authorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        Instant now = Instant.now();

        User author = new User("tester", "test@test.com", "password123", null);
        Channel channel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        UserDto authorDto = new UserDto(authorId, "tester", "test@test.com", null, true);

        MessageCreateRequest request =
                new MessageCreateRequest("예시 컨텐츠", channelId, authorId);
        MessageDto expected = new MessageDto(
                UUID.randomUUID(), now, now, "예시 컨텐츠", channelId, authorDto, List.of());

        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(userRepository.findById(authorId)).thenReturn(Optional.of(author));
        when(messageMapper.toDto(any(Message.class))).thenReturn(expected);

        // when
        MessageDto result = messageService.create(request, List.of());

        // then
        assertThat(result).isEqualTo(expected);
        verify(messageRepository).save(any(Message.class));
        verifyNoInteractions(binaryContentStorage);
    }

    @Test
    @DisplayName("메세지 생성 성공 테스트 - 첨부파일 포함")
    void createMessageSuccessWithAttachments() {
        // given
        UUID authorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        Instant now = Instant.now();

        User author = new User("tester", "test@test.com", "password123", null);
        Channel channel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        UserDto authorDto = new UserDto(authorId, "tester", "test@test.com", null, true);

        byte[] imageBytes = "image".getBytes();
        byte[] textBytes = "text".getBytes();
        List<BinaryContentCreateRequest> attachmentRequests = List.of(
                new BinaryContentCreateRequest("image.png", "image/png", imageBytes),
                new BinaryContentCreateRequest("memo.txt", "text/plain", textBytes));

        MessageCreateRequest request =
                new MessageCreateRequest("예시 컨텐츠", channelId, authorId);
        MessageDto expected = new MessageDto(
                UUID.randomUUID(), now, now, "예시 컨텐츠", channelId, authorDto,
                List.of(
                        new BinaryContentDto(UUID.randomUUID(), "image.png",
                                (long) imageBytes.length, "image/png"),
                        new BinaryContentDto(UUID.randomUUID(), "memo.txt",
                                (long) textBytes.length, "text/plain")));

        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(userRepository.findById(authorId)).thenReturn(Optional.of(author));
        when(messageMapper.toDto(any(Message.class))).thenReturn(expected);

        // when
        MessageDto result = messageService.create(request, attachmentRequests);

        // then
        assertThat(result).isEqualTo(expected);

        verify(binaryContentRepository, times(2)).save(any(BinaryContent.class));
        verify(binaryContentStorage).put(any(), eq(imageBytes));
        verify(binaryContentStorage).put(any(), eq(textBytes));

        ArgumentCaptor<Message> messageCaptor = ArgumentCaptor.forClass(Message.class);
        verify(messageRepository).save(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getAttachments())
                .extracting(BinaryContent::getFileName)
                .containsExactly("image.png", "memo.txt");
    }

    @Test
    @DisplayName("메세지 생성 실패 테스트 - 채널이 없음")
    void createMessageFailByChannelNotFound() {
        // given
        UUID authorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        MessageCreateRequest request =
                new MessageCreateRequest("예시 컨텐츠", channelId, authorId);
        when(channelRepository.findById(channelId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(ChannelNotFoundException.class,
                () -> messageService.create(request, List.of()));

        verify(messageRepository, never()).save(any(Message.class));
    }

    @Test
    @DisplayName("메세지 생성 실패 테스트 - 작성자가 없음")
    void createMessageFailByAuthorNotFound() {
        // given
        UUID authorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        Channel channel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        MessageCreateRequest request =
                new MessageCreateRequest("예시 컨텐츠", channelId, authorId);
        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(userRepository.findById(authorId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(UserNotFoundException.class,
                () -> messageService.create(request, List.of()));

        verify(messageRepository, never()).save(any(Message.class));
    }

    @Test
    @DisplayName("메세지 수정 성공 테스트")
    void updateMessageSuccess() {
        // given
        UUID authorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        Instant now = Instant.now();

        User author = new User("tester", "test@test.com", "password123", null);
        Channel channel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        Message message = new Message("기존 컨텐츠", channel, author, List.of());
        UserDto authorDto = new UserDto(authorId, "tester", "test@test.com", null, true);

        MessageUpdateRequest request =
                new MessageUpdateRequest("업데이트 컨텐츠");
        MessageDto expected = new MessageDto(
                messageId, now, now.plusSeconds(60), "업데이트 컨텐츠",
                channelId, authorDto, List.of());

        when(messageRepository.findById(messageId)).thenReturn(Optional.of(message));
        when(messageMapper.toDto(message)).thenReturn(expected);

        // when
        MessageDto result = messageService.update(messageId, request);

        // then
        assertThat(result).isEqualTo(expected);
        assertThat(message.getContent()).isEqualTo("업데이트 컨텐츠");
    }

    @Test
    @DisplayName("메세지 수정 실패 테스트 - 메세지가 없음")
    void updateMessageFailByNotFound() {
        // given
        UUID messageId = UUID.randomUUID();
        MessageUpdateRequest request = new MessageUpdateRequest("업데이트 컨텐츠");
        when(messageRepository.findById(messageId)).thenReturn(Optional.empty());

        // when, then
        assertThrows(MessageNotFoundException.class,
                () -> messageService.update(messageId, request));

        verifyNoInteractions(messageMapper);
    }

    @Test
    @DisplayName("메세지 삭제 성공 테스트")
    void deleteMessageSuccess() {
        // given
        UUID messageId = UUID.randomUUID();
        when(messageRepository.existsById(messageId)).thenReturn(true);
        // when
        messageService.delete(messageId);
        // then
        verify(messageRepository).deleteById(messageId);
    }

    @Test
    @DisplayName("메세지 삭제 실패 테스트 - 해당 메세지가 없음")
    void deleteMessageFailNotExist() {
        // given
        UUID messageId = UUID.randomUUID();
        when(messageRepository.existsById(messageId)).thenReturn(false);
        // when, then
        assertThrows(MessageNotFoundException.class,
                () -> messageService.delete(messageId));
        verify(messageRepository, never()).deleteById(messageId);
    }

    @Test
    @DisplayName("채널별 메세지 목록 조회 성공 테스트 - 다음 커서는 마지막 메세지의 생성 시각")
    void findAllByChannelIdSuccess() {
        // given
        UUID channelId = UUID.randomUUID();
        Instant cursor = Instant.now();
        Instant newerTime = cursor.minusSeconds(60);
        Instant olderTime = cursor.minusSeconds(120);
        Pageable pageable = PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "createdAt"));

        User author = new User("tester", "test@test.com", "password123", null);
        Channel channel = new Channel(ChannelType.PUBLIC, "public channel", "공용 채널입니다.");
        Message newer = new Message("최근 메세지", channel, author, List.of());
        Message older = new Message("이전 메세지", channel, author, List.of());

        UserDto authorDto =
                new UserDto(UUID.randomUUID(), "tester", "test@test.com", null, true);
        MessageDto newerDto = new MessageDto(UUID.randomUUID(), newerTime, newerTime,
                "최근 메세지", channelId, authorDto, List.of());
        MessageDto olderDto = new MessageDto(UUID.randomUUID(), olderTime, olderTime,
                "이전 메세지", channelId, authorDto, List.of());

        when(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable))
                .thenReturn(new SliceImpl<>(List.of(newer, older), pageable, true));
        when(messageMapper.toDto(newer)).thenReturn(newerDto);
        when(messageMapper.toDto(older)).thenReturn(olderDto);

        // when
        PageResponse<MessageDto> result =
                messageService.findAllByChannelId(channelId, cursor, pageable);

        // then
        assertThat(result.content()).containsExactly(newerDto, olderDto);
        assertThat(result.nextCursor()).isEqualTo(olderTime);
        assertThat(result.hasNext()).isTrue();
    }

    @Test
    @DisplayName("채널별 메세지 목록 조회 성공 테스트 - 메세지가 없으면 다음 커서는 null")
    void findAllByChannelIdEmpty() {
        // given
        UUID channelId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdAt"));

        when(messageRepository.findAllByChannelIdWithAuthor(
                eq(channelId), any(Instant.class), eq(pageable)))
                .thenReturn(new SliceImpl<>(List.of(), pageable, false));

        // when
        PageResponse<MessageDto> result =
                messageService.findAllByChannelId(channelId, null, pageable);

        // then
        assertThat(result.content()).isEmpty();
        assertThat(result.nextCursor()).isNull();
        assertThat(result.hasNext()).isFalse();
    }
}