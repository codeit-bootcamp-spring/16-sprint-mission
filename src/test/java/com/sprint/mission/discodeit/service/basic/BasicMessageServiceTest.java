package com.sprint.mission.discodeit.service.basic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import com.sprint.mission.discodeit.dto.data.MessageDto;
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
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

@ExtendWith(MockitoExtension.class)
class BasicMessageServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ChannelRepository channelRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MessageMapper messageMapper;
    @Mock
    private BinaryContentStorage binaryContentStorage;
    @Mock
    private BinaryContentRepository binaryContentRepository;
    // 의존성이 없는 단순 변환 로직이므로 실제 구현을 그대로 사용한다.
    @Spy
    private PageResponseMapper pageResponseMapper = new PageResponseMapper() {
    };

    @InjectMocks
    private BasicMessageService messageService;

    private final UUID messageId = UUID.randomUUID();
    private final UUID channelId = UUID.randomUUID();
    private final UUID authorId = UUID.randomUUID();
    private final Channel channel = new Channel(ChannelType.PUBLIC, "공지", "공지 채널");
    private final User author = new User("woody", "woody@test.com", "password", null);

    @Test
    @DisplayName("create 성공: 메시지와 첨부파일을 저장한다")
    void create_success() {
        // given
        byte[] bytes = "file".getBytes();
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
        BinaryContentCreateRequest attachment =
                new BinaryContentCreateRequest("file.txt", "text/plain", bytes);
        MessageDto expected = messageDto("안녕하세요", Instant.now());
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(userRepository.findById(authorId)).willReturn(Optional.of(author));
        given(messageMapper.toDto(any(Message.class))).willReturn(expected);

        // when
        MessageDto result = messageService.create(request, List.of(attachment));

        // then
        assertThat(result).isEqualTo(expected);
        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);
        then(messageRepository).should().save(captor.capture());
        assertThat(captor.getValue().getContent()).isEqualTo("안녕하세요");
        assertThat(captor.getValue().getAttachments())
                .extracting(BinaryContent::getFileName)
                .containsExactly("file.txt");
        then(binaryContentRepository).should().save(any(BinaryContent.class));
        then(binaryContentStorage).should().put(any(), eq(bytes));
    }

    @Test
    @DisplayName("create 실패: 존재하지 않는 채널이면 예외가 발생한다")
    void create_channelNotFound_fail() {
        // given
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
        given(channelRepository.findById(channelId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.create(request, List.of()))
                .isInstanceOf(ChannelNotFoundException.class);
        then(messageRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("create 실패: 존재하지 않는 작성자면 예외가 발생한다")
    void create_authorNotFound_fail() {
        // given
        MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
        given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
        given(userRepository.findById(authorId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.create(request, List.of()))
                .isInstanceOf(UserNotFoundException.class);
        then(messageRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("update 성공: 메시지 내용을 변경한다")
    void update_success() {
        // given
        Message message = new Message("안녕하세요", channel, author, List.of());
        MessageDto expected = messageDto("반갑습니다", Instant.now());
        given(messageRepository.findById(messageId)).willReturn(Optional.of(message));
        given(messageMapper.toDto(message)).willReturn(expected);

        // when
        MessageDto result = messageService.update(messageId, new MessageUpdateRequest("반갑습니다"));

        // then
        assertThat(result).isEqualTo(expected);
        assertThat(message.getContent()).isEqualTo("반갑습니다");
    }

    @Test
    @DisplayName("update 실패: 존재하지 않는 메시지면 예외가 발생한다")
    void update_messageNotFound_fail() {
        // given
        given(messageRepository.findById(messageId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(
                () -> messageService.update(messageId, new MessageUpdateRequest("반갑습니다")))
                .isInstanceOf(MessageNotFoundException.class);
    }

    @Test
    @DisplayName("delete 성공: 존재하는 메시지를 삭제한다")
    void delete_success() {
        // given
        given(messageRepository.existsById(messageId)).willReturn(true);

        // when
        messageService.delete(messageId);

        // then
        then(messageRepository).should().deleteById(messageId);
    }

    @Test
    @DisplayName("delete 실패: 존재하지 않는 메시지면 예외가 발생한다")
    void delete_messageNotFound_fail() {
        // given
        given(messageRepository.existsById(messageId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> messageService.delete(messageId))
                .isInstanceOf(MessageNotFoundException.class);
        then(messageRepository).should(never()).deleteById(any());
    }

    @Test
    @DisplayName("findAllByChannelId 성공: 마지막 메시지의 생성 시각을 다음 커서로 반환한다")
    void findAllByChannelId_success() {
        // given
        Instant cursor = Instant.parse("2025-01-01T00:00:10Z");
        Instant lastCreatedAt = Instant.parse("2025-01-01T00:00:01Z");
        Pageable pageable = PageRequest.of(0, 2);
        Message newer = new Message("두 번째", channel, author, List.of());
        Message older = new Message("첫 번째", channel, author, List.of());
        MessageDto newerDto = messageDto("두 번째", Instant.parse("2025-01-01T00:00:02Z"));
        MessageDto olderDto = messageDto("첫 번째", lastCreatedAt);
        given(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable))
                .willReturn(new SliceImpl<>(List.of(newer, older), pageable, true));
        given(messageMapper.toDto(newer)).willReturn(newerDto);
        given(messageMapper.toDto(older)).willReturn(olderDto);

        // when
        PageResponse<MessageDto> result =
                messageService.findAllByChannelId(channelId, cursor, pageable);

        // then
        assertThat(result.content()).containsExactly(newerDto, olderDto);
        assertThat(result.nextCursor()).isEqualTo(lastCreatedAt);
        assertThat(result.hasNext()).isTrue();
    }

    @Test
    @DisplayName("findAllByChannelId 실패: 메시지가 없으면 빈 페이지와 null 커서를 반환한다")
    void findAllByChannelId_noMessages_returnsEmpty() {
        // given
        Pageable pageable = PageRequest.of(0, 2);
        given(messageRepository.findAllByChannelIdWithAuthor(eq(channelId), any(Instant.class),
                eq(pageable)))
                .willReturn(new SliceImpl<>(List.of(), pageable, false));

        // when
        PageResponse<MessageDto> result =
                messageService.findAllByChannelId(channelId, null, pageable);

        // then
        assertThat(result.content()).isEmpty();
        assertThat(result.nextCursor()).isNull();
        assertThat(result.hasNext()).isFalse();
    }

    private MessageDto messageDto(String content, Instant createdAt) {
        return new MessageDto(messageId, createdAt, null, content, channelId, null, List.of());
    }
}