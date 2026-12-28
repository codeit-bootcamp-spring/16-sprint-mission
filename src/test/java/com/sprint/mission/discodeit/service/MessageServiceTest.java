package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.dto.PageResponse;
import com.sprint.mission.discodeit.dto.message.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.message.MessageFindAllRequest;
import com.sprint.mission.discodeit.dto.message.MessageUpdateRequest;
import com.sprint.mission.discodeit.entity.BinaryContent;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import com.sprint.mission.discodeit.fixture.MessageFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.MessageMapper;
import com.sprint.mission.discodeit.mapper.MessageMapperImpl;
import com.sprint.mission.discodeit.mapper.PageableMapper;
import com.sprint.mission.discodeit.mapper.PageableMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.basic.BasicMessageService;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.SliceImpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class MessageServiceTest {
    @Mock
    private MessageRepository messageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private BinaryContentRepository binaryContentRepository;

    @Mock
    private BinaryContentService binaryContentService;

    @Spy
    private PageableMapper pageableMapper = new PageableMapperImpl();

    @Spy
    private MessageMapper messageMapper = new MessageMapperImpl(
            new UserMapperImpl(new BinaryContentMapperImpl()), new BinaryContentMapperImpl());

    @InjectMocks
    private BasicMessageService messageService;

    // ===== 생성 =====

    @Test
    @DisplayName("메시지를 생성한다")
    void create_success() {
        // given
        User author = UserFixture.builder().id(UUID.randomUUID()).build();
        Channel channel = ChannelFixture.builder().id(UUID.randomUUID()).build();
        Message message = MessageFixture.builder()
                .id(UUID.randomUUID()).author(author).channel(channel).build();
        MessageCreateRequest request =
                MessageFixture.defaultCreateRequest(author.getId(), channel.getId());

        given(userRepository.findById(author.getId())).willReturn(Optional.of(author));
        given(channelRepository.findById(channel.getId())).willReturn(Optional.of(channel));
        given(messageRepository.save(any(Message.class))).willReturn(message);

        // when
        MessageDto result = messageService.create(request, null);

        // then
        assertThat(result.id()).isEqualTo(message.getId());
        assertThat(result.content()).isEqualTo(request.content());
        assertThat(result.channelId()).isEqualTo(channel.getId());
        assertThat(result.author().id()).isEqualTo(author.getId());
        then(binaryContentService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("존재하지 않는 작성자는 메시지를 생성할 수 없다")
    void create_fail_authorNotFound() {
        // given
        UUID authorId = UUID.randomUUID();
        MessageCreateRequest request =
                MessageFixture.defaultCreateRequest(authorId, UUID.randomUUID());
        given(userRepository.findById(authorId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.create(request, null))
                .isInstanceOf(UserNotFoundException.class);

        // then
        then(messageRepository).shouldHaveNoInteractions();
    }

    // ===== 수정 =====

    @Test
    @DisplayName("메시지 내용을 수정한다")
    void update_success() {
        // given
        Message message = MessageFixture.builder().id(UUID.randomUUID()).build();
        MessageUpdateRequest request = MessageFixture.defaultUpdateRequest();
        given(messageRepository.findById(message.getId())).willReturn(Optional.of(message));

        // when
        MessageDto result = messageService.update(message.getId(), request);

        // then
        assertThat(result.content()).isEqualTo(request.newContent());
        assertThat(message.getContent()).isEqualTo(request.newContent());
    }

    @Test
    @DisplayName("존재하지 않는 메시지는 수정할 수 없다")
    void update_fail_notFound() {
        // given
        UUID messageId = UUID.randomUUID();
        MessageUpdateRequest request = MessageFixture.defaultUpdateRequest();
        given(messageRepository.findById(messageId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.update(messageId, request))
                .isInstanceOf(MessageNotFoundException.class);

        // then
        then(messageMapper).shouldHaveNoInteractions();
    }

    // ===== 삭제 =====

    @Test
    @DisplayName("메시지와 첨부파일 메타데이터를 삭제한다")
    void delete_success() {
        // given
        List<BinaryContent> attachments = List.of(
                BinaryContentFixture.defaultBinaryContent(),
                BinaryContentFixture.defaultBinaryContent());
        Message message = MessageFixture.builder()
                .id(UUID.randomUUID()).attachments(attachments).build();
        given(messageRepository.findById(message.getId())).willReturn(Optional.of(message));

        // when
        messageService.delete(message.getId());

        // then
        then(messageRepository).should().delete(message);
    }

    @Test
    @DisplayName("존재하지 않는 메시지는 삭제할 수 없다")
    void delete_fail_notFound() {
        // given
        UUID messageId = UUID.randomUUID();
        given(messageRepository.findById(messageId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.delete(messageId))
                .isInstanceOf(MessageNotFoundException.class);

        // then
        then(messageRepository).should(never()).delete(any(Message.class));
    }

    // ===== 목록 조회 =====

    @Test
    @DisplayName("채널의 메시지 목록을 조회한다")
    void findMessagesByChannelIdWithCursor_success() {
        // given
        UUID channelId = UUID.randomUUID();
        Instant cursor = Instant.now();
        MessageFindAllRequest request = new MessageFindAllRequest(channelId, cursor);
        Pageable pageable = PageRequest.of(0, 10);
        List<Message> messages = List.of(
                MessageFixture.builder().id(UUID.randomUUID()).build(),
                MessageFixture.builder().id(UUID.randomUUID()).build());

        given(messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channelId, cursor, pageable))
                .willReturn(new SliceImpl<>(messages, pageable, false));

        // when
        PageResponse<MessageDto> response =
                messageService.findMessagesByChannelIdWithCursor(request, pageable);

        // then
        assertThat(response.content()).extracting(MessageDto::id)
                .containsExactly(messages.get(0).getId(), messages.get(1).getId());
        assertThat(response.hasNext()).isFalse();
        assertThat(response.nextCursor()).isNull();
        then(messageRepository).should().fetchAttachmentsByMessages(messages);
    }

    @Test
    @DisplayName("조회할 메시지가 없으면 빈 목록을 반환한다")
    void findMessagesByChannelIdWithCursor_fail_emptyList() {
        // given
        UUID channelId = UUID.randomUUID();
        Instant cursor = Instant.now();
        MessageFindAllRequest request = new MessageFindAllRequest(channelId, cursor);
        Pageable pageable = PageRequest.of(0, 10);

        given(messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channelId, cursor, pageable))
                .willReturn(new SliceImpl<>(List.of(), pageable, false));

        // when
        PageResponse<MessageDto> response =
                messageService.findMessagesByChannelIdWithCursor(request, pageable);

        // then
        assertThat(response.content()).isEmpty();
        assertThat(response.hasNext()).isFalse();
        then(messageRepository).should(never()).fetchAttachmentsByMessages(anyList());
    }
}
