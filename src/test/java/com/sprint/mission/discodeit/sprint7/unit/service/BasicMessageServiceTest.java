package com.sprint.mission.discodeit.sprint7.unit.service;

import com.sprint.mission.discodeit.dto.MessageCreateRequest;
import com.sprint.mission.discodeit.dto.MessageUpdateRequest;
import com.sprint.mission.discodeit.dto.MessageDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.MessageMapperImpl;
import com.sprint.mission.discodeit.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.service.BinaryContentService;
import com.sprint.mission.discodeit.service.basic.BasicMessageService;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.exception.ResourceNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.domain.Sort;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.BDDMockito.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

class BasicMessageServiceTest {
    private final MessageRepository messages = mock(MessageRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ChannelRepository channels = mock(ChannelRepository.class);
    private final ReadStatusRepository statuses = mock(ReadStatusRepository.class);
    private final UserDtoReader reader = mock(UserDtoReader.class);
    private final User author = new User("alice", "alice@example.com", "encoded-password");
    private final Channel channel = new Channel("general", "description");
    private final BasicMessageService service = new BasicMessageService(
            messages, users, channels, mock(BinaryContentRepository.class), statuses, reader,
            new BinaryContentMapperImpl(), new MessageMapperImpl(), mock(PageResponseMapper.class),
            mock(BinaryContentService.class));

    @Test
    void createSavesMessageInPublicChannel() {
        given(users.findById(author.getId())).willReturn(Optional.of(author));
        given(channels.findById(channel.getId())).willReturn(Optional.of(channel));
        given(messages.saveAndFlush(any(Message.class))).willAnswer(call -> call.getArgument(0));

        var result = service.create(new MessageCreateRequest("hello", channel.getId(), author.getId(), List.of()));

        assertEquals("hello", result.content());
        assertEquals(channel.getId(), result.channelId());
        then(messages).should().saveAndFlush(argThat(message -> author.getId().equals(message.getAuthorId())));
    }

    @Test
    void createRejectsNonParticipantInPrivateChannel() {
        var privateChannel = new Channel(ChannelType.PRIVATE, null, null);
        given(users.findById(author.getId())).willReturn(Optional.of(author));
        given(channels.findById(privateChannel.getId())).willReturn(Optional.of(privateChannel));
        given(statuses.findByUser_IdAndChannel_Id(author.getId(), privateChannel.getId()))
                .willReturn(Optional.empty());

        assertThrows(InvalidInputException.class, () -> service.create(
                new MessageCreateRequest("hello", privateChannel.getId(), author.getId(), List.of())));

        then(messages).shouldHaveNoInteractions();
    }

    @Test
    void updateChangesExistingMessageContent() {
        var message = new Message("before", author, channel);
        given(messages.findById(message.getId())).willReturn(Optional.of(message));
        given(reader.findByIds(List.of(author.getId()))).willReturn(Map.of());

        var result = service.update(new MessageUpdateRequest(message.getId(), "after"));

        assertEquals("after", message.getContent());
        assertEquals("after", result.content());
        then(messages).should().flush();
    }

    @Test
    void updateRejectsMissingMessageWithoutFlushing() {
        var id = UUID.randomUUID();
        given(messages.findById(id)).willReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.update(new MessageUpdateRequest(id, "after")));

        then(messages).should(never()).flush();
    }

    @Test
    void deleteRemovesExistingMessage() {
        var message = new Message("hello", author, channel);
        given(messages.findById(message.getId())).willReturn(Optional.of(message));

        service.delete(message.getId());

        then(messages).should().deleteAll(List.of(message));
    }

    @Test
    void deleteRejectsMissingMessageWithoutDeleting() {
        var id = UUID.randomUUID();
        given(messages.findById(id)).willReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.delete(id));

        then(messages).should(never()).deleteAll(any());
    }

    @Test
    void findAllByChannelIdReturnsMessagePage() {
        var message = new Message("hello", author, channel);
        var id = channel.getId();
        var page = PageRequest.of(0, 50, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        given(channels.existsById(id)).willReturn(true);
        given(messages.findByChannel_Id(id, page))
                .willReturn(new SliceImpl<>(List.of(message), page, false));
        given(reader.findByIds(List.of(author.getId()))).willReturn(Map.of());

        var result = service.findAllByChannelId(id, 0);

        assertEquals(List.of(message.getId()), result.content().stream().map(MessageDto::id).toList());
        assertEquals(0, result.number());
        assertFalse(result.hasNext());
    }

    @Test
    void findAllByChannelIdRejectsMissingChannelBeforeQueryingMessages() {
        var id = UUID.randomUUID();
        given(channels.existsById(id)).willReturn(false);

        assertThrows(ResourceNotFoundException.class, () -> service.findAllByChannelId(id, 0));

        then(messages).shouldHaveNoInteractions();
    }
}
