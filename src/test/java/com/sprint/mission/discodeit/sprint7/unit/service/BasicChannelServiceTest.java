package com.sprint.mission.discodeit.sprint7.unit.service;

import com.sprint.mission.discodeit.dto.ChannelUpdateRequest;
import com.sprint.mission.discodeit.dto.PrivateChannelCreateRequest;
import com.sprint.mission.discodeit.dto.PublicChannelCreateRequest;
import com.sprint.mission.discodeit.exception.InvalidInputException;
import com.sprint.mission.discodeit.exception.PrivateChannelMinimumParticipantsException;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.mapper.BinaryContentMapperImpl;
import com.sprint.mission.discodeit.mapper.ChannelMapperImpl;
import com.sprint.mission.discodeit.mapper.UserMapperImpl;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import com.sprint.mission.discodeit.service.basic.UserDtoReader;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.*;

class BasicChannelServiceTest {
    private final ChannelRepository channels = mock(ChannelRepository.class);
    private final ReadStatusRepository statuses = mock(ReadStatusRepository.class);
    private final MessageRepository messages = mock(MessageRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final UserDtoReader userDtoReader = new UserDtoReader(users, new UserMapperImpl(new BinaryContentMapperImpl()));
    private final MessageService messageService = mock(MessageService.class);
    private final BasicChannelService service = new BasicChannelService(channels, statuses, messages,
            users, messageService, userDtoReader, new ChannelMapperImpl());

    @Test
    void createPublicSavesPublicChannel() {
        given(channels.save(any(Channel.class))).willAnswer(call -> call.getArgument(0));

        var result = service.createPublic(new PublicChannelCreateRequest("general", "description"));

        assertEquals(ChannelType.PUBLIC, result.type());
        assertEquals("general", result.name());
        then(channels).should().save(argThat(channel -> channel.getType() == ChannelType.PUBLIC));
    }

    @Test
    void createPublicRejectsNullRequestBeforeSaving() {
        assertThrows(InvalidInputException.class, () -> service.createPublic(null));

        then(channels).shouldHaveNoInteractions();
    }

    @Test
    void createPrivateSavesChannelAndReadStatusForEachParticipant() {
        var first = new User("first", "first@example.com", "password");
        var second = new User("second", "second@example.com", "password");
        var ids = List.of(first.getId(), second.getId());
        given(users.findAllById(ids)).willReturn(List.of(first, second));
        given(channels.save(any(Channel.class))).willAnswer(call -> call.getArgument(0));

        var result = service.createPrivate(new PrivateChannelCreateRequest(ids));

        assertEquals(ChannelType.PRIVATE, result.type());
        then(statuses).should().save(argThat(status -> ids.get(0).equals(status.getUserId())
                && result.id().equals(status.getChannelId())));
        then(statuses).should().save(argThat(status -> ids.get(1).equals(status.getUserId())
                && result.id().equals(status.getChannelId())));
    }

    @Test
    void createPrivateRejectsDuplicateParticipantBeforeQueryingRepository() {
        var id = UUID.randomUUID();

        assertThrows(PrivateChannelMinimumParticipantsException.class,
                () -> service.createPrivate(new PrivateChannelCreateRequest(List.of(id, id))));

        then(users).shouldHaveNoInteractions();
        then(channels).shouldHaveNoInteractions();
    }

    @Test
    void updateChangesPublicNameAndKeepsOmittedDescription() {
        var channel = new Channel("before", "description");
        given(channels.findById(channel.getId())).willReturn(Optional.of(channel));

        service.update(new ChannelUpdateRequest(channel.getId(), "after", null));

        assertEquals("after", channel.getName());
        assertEquals("description", channel.getDescription());
    }

    @Test
    void updateRejectsPrivateChannelWithItsIdInDetails() {
        var channel = new Channel(ChannelType.PRIVATE, null, null);
        given(channels.findById(channel.getId())).willReturn(Optional.of(channel));

        var error = assertThrows(PrivateChannelUpdateException.class,
                () -> service.update(new ChannelUpdateRequest(channel.getId(), "after", null)));

        assertEquals(channel.getId(), error.getDetails().get("channelId"));
        assertNull(channel.getName());
    }

    @Test
    void deleteRemovesMessagesBeforeDeletingChannel() {
        var channel = new Channel("general", "description");
        var id = channel.getId();
        given(channels.findById(id)).willReturn(Optional.of(channel));

        service.delete(id);

        var order = inOrder(messageService, channels);
        then(messageService).should(order).deleteAllByChannelId(id);
        then(channels).should(order).delete(channel);
    }

    @Test
    void deleteRejectsMissingChannelWithoutDeletingMessages() {
        var id = UUID.randomUUID();
        given(channels.findById(id)).willReturn(Optional.empty());

        assertThrows(ChannelNotFoundException.class, () -> service.delete(id));

        then(messageService).shouldHaveNoInteractions();
        then(channels).should(never()).delete(any(Channel.class));
    }

    @Test
    void batchesLatestTimesAndParticipantsForVisibleChannels() {
        var user = new User("reader", "reader@example.com", "password");
        var publicChannel = new Channel("public", "test");
        var privateChannel = new Channel(ChannelType.PRIVATE, null, null);
        var participant = mock(ReadStatusRepository.ChannelParticipant.class);
        given(participant.getChannelId()).willReturn(privateChannel.getId());
        given(participant.getUserId()).willReturn(user.getId());
        var channelIds = List.of(publicChannel.getId(), privateChannel.getId());
        var latest = mock(MessageRepository.LatestMessage.class);
        given(latest.getChannelId()).willReturn(publicChannel.getId());
        given(latest.getCreatedAt()).willReturn(Instant.EPOCH);
        given(channels.findAllByType(ChannelType.PUBLIC)).willReturn(List.of(publicChannel));
        given(statuses.findChannelsByUserId(user.getId())).willReturn(List.of(privateChannel));
        given(statuses.findParticipantsByChannelIds(List.of(privateChannel.getId()))).willReturn(List.of(participant));
        given(messages.findLatestByChannelIds(argThat(ids -> List.copyOf(ids).equals(channelIds)))).willReturn(List.of(latest));

        var summary = mock(UserRepository.UserSummary.class);
        given(summary.getId()).willReturn(user.getId());
        given(summary.getUsername()).willReturn(user.getUsername());
        given(users.findSummariesByIds(List.of(user.getId()))).willReturn(List.of(summary));

        var result = service.findAllByUserId(user.getId());

        assertEquals(channelIds, result.stream().map(channel -> channel.id()).toList());
        assertEquals(Instant.EPOCH, result.get(0).lastMessageAt());
        assertNull(result.get(1).lastMessageAt());
        assertEquals(List.of(user.getId()), result.get(1).participantUserIds());
        then(messages).should().findLatestByChannelIds(anyCollection());
        then(messages).shouldHaveNoMoreInteractions();
        then(channels).should(never()).findAll();
        then(statuses).should(never()).findAll();
    }

    @Test
    void emptyChannelListDoesNotLoadMessages() {
        assertTrue(service.findAllByUserId(UUID.randomUUID()).isEmpty());
        then(messages).shouldHaveNoInteractions();
    }
}
