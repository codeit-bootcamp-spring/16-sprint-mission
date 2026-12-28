
package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.MessageCursor;
import com.sprint.mission.discodeit.dto.request.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.request.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.InvalidRequestException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

  @Mock
  private MessageRepository repository;

  @Mock
  private ChannelRepository channelRepository;

  @Mock
  private UserRepository userRepository;

  @Mock
  private ReadStatusRepository readStatusRepository;

  @Mock
  private BinaryContentService binaryContentService;

  @Mock
  private MessageMapper mapper;

  @Mock
  private PageResponseMapper pageResponseMapper;

  @InjectMocks
  private MessageService service;

  @Test
  void 메시지생성_성공() {
    UUID channelId = UUID.randomUUID();
    UUID authorId = UUID.randomUUID();

    Channel channel = new Channel(
        ChannelType.PUBLIC,
        "general",
        null
    );

    User author = new User(
        "tester",
        "tester@example.com",
        "password"
    );

    given(channelRepository.findById(channelId))
        .willReturn(Optional.of(channel));

    given(userRepository.findById(authorId))
        .willReturn(Optional.of(author));

    given(repository.save(any(Message.class)))
        .willAnswer(invocation -> invocation.getArgument(0));

    service.create(
        new MessageCreateRequest(
            "hello",
            channelId,
            authorId
        ),
        List.of()
    );

    verify(repository).save(any(Message.class));
  }

  @Test
  void 메시지생성_실패_빈내용() {
    assertThatThrownBy(() ->
        service.create(
            new MessageCreateRequest(
                " ",
                UUID.randomUUID(),
                UUID.randomUUID()
            ),
            List.of()
        )
    ).isInstanceOf(InvalidRequestException.class);
  }

  @Test
  void 메시지수정_성공() {
    UUID messageId = UUID.randomUUID();

    Message message = new Message(
        "old content",
        new Channel(
            ChannelType.PUBLIC,
            "general",
            null
        ),
        new User(
            "tester",
            "tester@example.com",
            "password"
        )
    );

    given(repository.findById(messageId))
        .willReturn(Optional.of(message));

    service.update(
        messageId,
        new MessageUpdateRequest("new content")
    );

    assertThat(message.getContent()).isEqualTo("new content");
  }

  @Test
  void 메시지수정_실패_없는메시지() {
    UUID messageId = UUID.randomUUID();

    given(repository.findById(messageId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() ->
        service.update(
            messageId,
            new MessageUpdateRequest("new content")
        )
    ).isInstanceOf(MessageNotFoundException.class);
  }

  @Test
  void 메시지삭제_성공() {
    UUID messageId = UUID.randomUUID();

    Message message = new Message(
        "hello",
        new Channel(ChannelType.PUBLIC, "general", null),
        new User("tester", "tester@example.com", "password")
    );

    given(repository.findById(messageId))
        .willReturn(Optional.of(message));

    service.delete(messageId);

    verify(repository).delete(message);
  }

  @Test
  void 메시지삭제_실패_없는메시지() {
    UUID messageId = UUID.randomUUID();

    given(repository.findById(messageId))
        .willReturn(Optional.empty());

    assertThatThrownBy(() -> service.delete(messageId))
        .isInstanceOf(MessageNotFoundException.class);
  }

  @Test
  void 메시지조회_성공_첫페이지() {
    UUID channelId = UUID.randomUUID();

    given(channelRepository.existsById(channelId))
        .willReturn(true);

    given(repository.findByChannel_Id(
        eq(channelId),
        any(Pageable.class)
    )).willReturn(
        new SliceImpl<>(
            List.of(),
            PageRequest.of(0, 20),
            false
        )
    );

    service.findAllByChannelId(
        channelId,
        null,
        PageRequest.of(
            0,
            20,
            Sort.by(Sort.Direction.DESC, "createdAt")
        )
    );

    verify(repository).findByChannel_Id(
        eq(channelId),
        any(Pageable.class)
    );
  }

  @Test
  void 메시지조회_성공_복합커서() {
    UUID channelId = UUID.randomUUID();
    UUID cursorId = UUID.randomUUID();

    Instant cursorTime =
        Instant.parse("2026-12-01T10:00:00Z");

    String cursor = new MessageCursor(
        cursorTime,
        cursorId
    ).encode();

    given(channelRepository.existsById(channelId))
        .willReturn(true);

    given(repository.findNextPageDesc(
        eq(channelId),
        eq(cursorTime),
        eq(cursorId),
        any(Pageable.class)
    )).willReturn(
        new SliceImpl<>(
            List.of(),
            PageRequest.of(0, 20),
            false
        )
    );

    service.findAllByChannelId(
        channelId,
        cursor,
        PageRequest.of(
            0,
            20,
            Sort.by(Sort.Direction.DESC, "createdAt")
        )
    );

    verify(repository).findNextPageDesc(
        eq(channelId),
        eq(cursorTime),
        eq(cursorId),
        any(Pageable.class)
    );
  }

  @Test
  void 메시지조회_실패_없는채널() {
    UUID channelId = UUID.randomUUID();

    given(channelRepository.existsById(channelId))
        .willReturn(false);

    assertThatThrownBy(() ->
        service.findAllByChannelId(
            channelId,
            null,
            PageRequest.of(0, 20)
        )
    ).isInstanceOf(ChannelNotFoundException.class);
  }

  @Test
  void 메시지조회_실패_잘못된커서() {
    UUID channelId = UUID.randomUUID();

    given(channelRepository.existsById(channelId))
        .willReturn(true);

    assertThatThrownBy(() ->
        service.findAllByChannelId(
            channelId,
            "invalid-cursor",
            PageRequest.of(0, 20)
        )
    ).isInstanceOf(InvalidRequestException.class);
  }
}
