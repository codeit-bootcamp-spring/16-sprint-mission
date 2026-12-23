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
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
  @Mock
  private PageResponseMapper pageResponseMapper;

  @InjectMocks
  private BasicMessageService messageService;

  private final Channel channel = new Channel(ChannelType.PUBLIC, "공지", null);
  private final User author = new User("jiseop", "jiseop@test.com", "password", null);

  @Test
  @DisplayName("메시지 생성 성공 - 첨부파일도 함께 저장한다")
  void create_success() {
    // given
    UUID channelId = UUID.randomUUID();
    UUID authorId = UUID.randomUUID();
    MessageCreateRequest request = new MessageCreateRequest("안녕하세요", channelId, authorId);
    BinaryContentCreateRequest attachment =
        new BinaryContentCreateRequest("a.txt", "text/plain", "file".getBytes());
    MessageDto expected = messageDto(UUID.randomUUID(), "안녕하세요", Instant.now());
    given(channelRepository.findById(channelId)).willReturn(Optional.of(channel));
    given(userRepository.findById(authorId)).willReturn(Optional.of(author));
    given(messageMapper.toDto(any(Message.class))).willReturn(expected);

    // when
    MessageDto result = messageService.create(request, List.of(attachment));

    // then
    assertThat(result).isEqualTo(expected);
    then(binaryContentRepository).should().save(any(BinaryContent.class));
    then(binaryContentStorage).should().put(any(), any());
    then(messageRepository).should().save(any(Message.class));
  }

  @Test
  @DisplayName("메시지 생성 실패 - 존재하지 않는 채널")
  void create_fail_channelNotFound() {
    // given
    UUID channelId = UUID.randomUUID();
    MessageCreateRequest request =
        new MessageCreateRequest("안녕하세요", channelId, UUID.randomUUID());
    given(channelRepository.findById(channelId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(() -> messageService.create(request, List.of()))
        .isInstanceOf(ChannelNotFoundException.class);
    then(messageRepository).should(never()).save(any(Message.class));
  }

  @Test
  @DisplayName("메시지 수정 성공")
  void update_success() {
    // given
    UUID messageId = UUID.randomUUID();
    Message message = new Message("이전 내용", channel, author, List.of());
    MessageDto expected = messageDto(messageId, "새 내용", Instant.now());
    given(messageRepository.findById(messageId)).willReturn(Optional.of(message));
    given(messageMapper.toDto(message)).willReturn(expected);

    // when
    MessageDto result = messageService.update(messageId, new MessageUpdateRequest("새 내용"));

    // then
    assertThat(result).isEqualTo(expected);
    assertThat(message.getContent()).isEqualTo("새 내용");
  }

  @Test
  @DisplayName("메시지 수정 실패 - 존재하지 않는 메시지")
  void update_fail_messageNotFound() {
    // given
    UUID messageId = UUID.randomUUID();
    given(messageRepository.findById(messageId)).willReturn(Optional.empty());

    // when & then
    assertThatThrownBy(
        () -> messageService.update(messageId, new MessageUpdateRequest("새 내용")))
        .isInstanceOf(MessageNotFoundException.class);
  }

  @Test
  @DisplayName("메시지 삭제 성공")
  void delete_success() {
    // given
    UUID messageId = UUID.randomUUID();
    given(messageRepository.existsById(messageId)).willReturn(true);

    // when
    messageService.delete(messageId);

    // then
    then(messageRepository).should().deleteById(messageId);
  }

  @Test
  @DisplayName("메시지 삭제 실패 - 존재하지 않는 메시지")
  void delete_fail_messageNotFound() {
    // given
    UUID messageId = UUID.randomUUID();
    given(messageRepository.existsById(messageId)).willReturn(false);

    // when & then
    assertThatThrownBy(() -> messageService.delete(messageId))
        .isInstanceOf(MessageNotFoundException.class);
    then(messageRepository).should(never()).deleteById(messageId);
  }

  @Test
  @DisplayName("채널의 메시지 목록 조회 성공 - 마지막 메시지의 생성 시간이 다음 커서가 된다")
  void findAllByChannelId_success() {
    // given
    UUID channelId = UUID.randomUUID();
    Instant cursor = Instant.parse("2026-01-01T00:00:00Z");
    Instant lastCreatedAt = cursor.minusSeconds(10);
    Pageable pageable = PageRequest.of(0, 50);
    Message message = new Message("안녕하세요", channel, author, List.of());
    MessageDto messageDto = messageDto(UUID.randomUUID(), "안녕하세요", lastCreatedAt);
    PageResponse<MessageDto> expected =
        new PageResponse<>(List.of(messageDto), lastCreatedAt, 50, false, null);

    given(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable))
        .willReturn(new SliceImpl<>(List.of(message), pageable, false));
    given(messageMapper.toDto(message)).willReturn(messageDto);
    given(pageResponseMapper.<MessageDto>fromSlice(any(), eq(lastCreatedAt))).willReturn(expected);

    // when
    PageResponse<MessageDto> result =
        messageService.findAllByChannelId(channelId, cursor, pageable);

    // then
    assertThat(result).isEqualTo(expected);
  }

  @Test
  @DisplayName("채널의 메시지 목록 조회 - 메시지가 없으면 다음 커서는 null이다")
  void findAllByChannelId_empty() {
    // given
    UUID channelId = UUID.randomUUID();
    Instant cursor = Instant.parse("2026-01-01T00:00:00Z");
    Pageable pageable = PageRequest.of(0, 50);
    PageResponse<MessageDto> expected = new PageResponse<>(List.of(), null, 50, false, null);
    given(messageRepository.findAllByChannelIdWithAuthor(channelId, cursor, pageable))
        .willReturn(new SliceImpl<>(List.of(), pageable, false));
    given(pageResponseMapper.<MessageDto>fromSlice(any(), eq(null))).willReturn(expected);

    // when
    PageResponse<MessageDto> result =
        messageService.findAllByChannelId(channelId, cursor, pageable);

    // then
    assertThat(result.content()).isEmpty();
    assertThat(result.nextCursor()).isNull();
  }

  private MessageDto messageDto(UUID id, String content, Instant createdAt) {
    return new MessageDto(id, createdAt, null, content, UUID.randomUUID(), null, List.of());
  }
}
