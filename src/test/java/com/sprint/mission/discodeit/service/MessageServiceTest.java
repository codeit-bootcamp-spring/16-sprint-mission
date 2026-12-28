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
import com.sprint.mission.discodeit.entity.UserStatus;
import com.sprint.mission.discodeit.exception.message.MessageNotFoundException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.fixture.BinaryContentFixture;
import com.sprint.mission.discodeit.fixture.ChannelFixture;
import com.sprint.mission.discodeit.fixture.MessageFixture;
import com.sprint.mission.discodeit.fixture.UserFixture;
import com.sprint.mission.discodeit.fixture.UserStatusFixture;
import com.sprint.mission.discodeit.mapper.BinaryContentMapper;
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
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
public class MessageServiceTest {
    private final BinaryContentMapper binaryContentMapper = new BinaryContentMapperImpl();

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
            new UserMapperImpl(binaryContentMapper), binaryContentMapper);

    @InjectMocks
    private BasicMessageService messageService;

    @Test
    @DisplayName("메시지 생성 성공")
    void createSuccess() {
        // given
        User author = UserFixture.createUser();
        UserStatus userStatus = UserStatusFixture.createUserStatus(author);
        Channel channel = ChannelFixture.createPublicChannel();
        Message message = MessageFixture.createMessage(author, channel);
        MessageCreateRequest request = MessageFixture.messageCreateRequest(author.getId(), channel.getId());

        given(userRepository.findById(author.getId())).willReturn(Optional.of(author));
        given(channelRepository.findById(channel.getId())).willReturn(Optional.of(channel));
        given(messageRepository.save(any(Message.class))).willReturn(message);

        // when
        MessageDto result = messageService.create(request, null);

        // then
        assertThat(result).isNotNull();
        assertThat(result.content()).isEqualTo(request.content());
        assertThat(result.channelId()).isEqualTo(channel.getId());
        assertThat(result.author().id()).isEqualTo(author.getId());
        assertThat(result.author().username()).isEqualTo(author.getUsername());

        then(userRepository).should().findById(author.getId());
        then(channelRepository).should().findById(channel.getId());
        then(messageRepository).should().save(any(Message.class));
        then(messageMapper).should().toDto(any(Message.class));
    }

    @Test
    @DisplayName("존재하지 않는 작성자로 메시지 생성 실패")
    void createFailWhenAuthorNotFound() {
        // given
        UUID authorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        MessageCreateRequest request = new MessageCreateRequest(authorId, "안녕하세요!", channelId);

        given(userRepository.findById(authorId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.create(request, null)).isInstanceOf(
                UserNotFoundException.class);

        then(userRepository).should().findById(authorId);
        then(channelRepository).shouldHaveNoInteractions();
        then(messageRepository).shouldHaveNoInteractions();
        then(messageMapper).shouldHaveNoInteractions();
        then(binaryContentService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("메시지 수정 성공")
    void updateSuccess() {
        // given
        User user = UserFixture.createUser();
        UserStatus userStatus = UserStatusFixture.createUserStatus(user);
        Channel channel = ChannelFixture.createPublicChannel();
        Message message = MessageFixture.createMessage(user, channel);
        MessageUpdateRequest request = MessageFixture.messageUpdateRequest();

        given(messageRepository.findById(message.getId()))
                .willReturn(Optional.of(message));

        // when
        MessageDto result = messageService.update(message.getId(), request);

        // then
        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(message.getId());
        assertThat(result.content()).isEqualTo(request.newContent());
        assertThat(message.getContent()).isEqualTo(request.newContent());

        then(messageRepository).should().findById(message.getId());
        then(messageMapper).should().toDto(message);
    }

    @Test
    @DisplayName("존재하지 않는 메시지 수정 실패")
    void updateFailWhenMessageNotFound() {
        // given
        UUID messageId = UUID.randomUUID();
        MessageUpdateRequest request = new MessageUpdateRequest("수정된 메시지");

        given(messageRepository.findById(messageId))
                .willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.update(messageId, request))
                .isInstanceOf(MessageNotFoundException.class);

        then(messageRepository).should().findById(messageId);
        then(messageMapper).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("메시지 삭제 성공")
    void deleteSuccess() {
        // given
        Message message = MessageFixture.createMessage();
        UUID messageId = message.getId();

        List<BinaryContent> attachments = List.of(
                BinaryContentFixture.createBinaryContent(),
                BinaryContentFixture.createBinaryContent()
        );

        attachments.forEach(message::addAttachment);

        given(messageRepository.findById(messageId))
                .willReturn(Optional.of(message));

        // when
        messageService.delete(messageId);

        // then
        then(messageRepository).should().findById(messageId);
        then(messageRepository).should().delete(message);
    }

    @Test
    @DisplayName("존재하지 않는 메시지 삭제 실패")
    void deleteFailWhenMessageNotFound() {
        // given
        UUID messageId = UUID.randomUUID();

        given(messageRepository.findById(messageId))
                .willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> messageService.delete(messageId))
                .isInstanceOf(MessageNotFoundException.class);

        then(binaryContentRepository).shouldHaveNoInteractions();
        then(messageRepository).should(never()).delete(any(Message.class));
    }

    @Test
    @DisplayName("채널 메시지 목록 조회 성공")
    void findMessagesByChannelIdWithCursorSuccess() {
        // given
        Channel channel = ChannelFixture.createPublicChannel();
        Instant cursor = Instant.now();

        MessageFindAllRequest request = MessageFixture.messageFindAllRequest(channel.getId(), cursor);
        Pageable pageable = PageRequest.of(0, 10);

        User author1 = UserFixture.createUser();
        UserStatusFixture.createUserStatus(author1);

        User author2 = UserFixture.createUser();
        UserStatusFixture.createUserStatus(author2);

        List<Message> messages = List.of(
                MessageFixture.createMessage(author1, channel),
                MessageFixture.createMessage(author2, channel)
        );

        Slice<Message> slice = new SliceImpl<>(messages, pageable, false);

        given(messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                channel.getId(), cursor, pageable
        )).willReturn(slice);

        // when
        PageResponse<MessageDto> result = messageService.findMessagesByChannelIdWithCursor(request, pageable);

        // then
        assertThat(result).isNotNull();
        assertThat(result.content().size()).isEqualTo(2);
        assertThat(result.hasNext()).isFalse();
        assertThat(result.nextCursor()).isEqualTo(messages.get(1).getCreatedAt());

        assertThat(result.content().get(0).author().id()).isEqualTo(author1.getId());
        assertThat(result.content().get(0).content()).isEqualTo(messages.get(0).getContent());

        then(messageRepository).should()
                .findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(channel.getId(), cursor, pageable);
        then(messageRepository).should().fetchAttachmentsByMessages(messages);
    }

    @Test
    @DisplayName("존재하지 않는 채널 ID로 메시지 목록 조회 시 빈 목록 반환")
    void findMessagesByChannelIdWithCursor_WhenChannelNotExists_ReturnsEmptyList() {
        // given
        UUID invalidChannelId = UUID.randomUUID();
        Instant cursor = Instant.now();

        MessageFindAllRequest request = MessageFixture.messageFindAllRequest(invalidChannelId, cursor);
        Pageable pageable = PageRequest.of(0, 10);

        Slice<Message> emptySlice = new SliceImpl<>(List.of(), pageable, false);
        given(messageRepository.findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(
                invalidChannelId, cursor, pageable
        )).willReturn(emptySlice);

        // when
        PageResponse<MessageDto> response = messageService.findMessagesByChannelIdWithCursor(request, pageable);

        // then
        assertThat(response.content().size()).isEqualTo(0);
        assertThat(response.hasNext()).isFalse();

        then(messageRepository).should()
                .findAllByChannelIdAndCreatedAtLessThanOrderByCreatedAtDesc(invalidChannelId, cursor, pageable);
        then(messageRepository).should(never())
                .fetchAttachmentsByMessages(anyList());
    }
}