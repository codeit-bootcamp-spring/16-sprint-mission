package com.sprint.mission.discodeit;

import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.service.MessageService;
import com.sprint.mission.discodeit.service.basic.BasicChannelService;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChannelListQueryTest {
    private final ChannelRepository channels = mock(ChannelRepository.class);
    private final ReadStatusRepository statuses = mock(ReadStatusRepository.class);
    private final MessageRepository messages = mock(MessageRepository.class);
    private final BasicChannelService service =
            new BasicChannelService(channels, statuses, messages, mock(UserRepository.class), mock(MessageService.class));

    @Test
    void batchesLatestTimesAndParticipantsForVisibleChannels() {
        var user = new User("reader", "reader@example.com", "password");
        var publicChannel = new Channel("public", "test");
        var privateChannel = new Channel(ChannelType.PRIVATE, null, null);
        var status = new ReadStatus(user, privateChannel, Instant.now());
        var channelIds = List.of(publicChannel.getId(), privateChannel.getId());
        var latest = mock(MessageRepository.LatestMessage.class);
        when(latest.getChannelId()).thenReturn(publicChannel.getId());
        when(latest.getCreatedAt()).thenReturn(Instant.EPOCH);
        when(channels.findAllByType(ChannelType.PUBLIC)).thenReturn(List.of(publicChannel));
        when(statuses.findAllByUser_Id(user.getId())).thenReturn(List.of(status));
        when(statuses.findAllByChannel_IdIn(List.of(privateChannel.getId()))).thenReturn(List.of(status));
        when(messages.findLatestByChannelIds(argThat(ids -> List.copyOf(ids).equals(channelIds))))
                .thenReturn(List.of(latest));

        var result = service.findAllByUserId(user.getId());

        assertEquals(channelIds, result.stream().map(channel -> channel.id()).toList());
        assertEquals(Instant.EPOCH, result.get(0).lastMessageAt());
        assertNull(result.get(1).lastMessageAt());
        assertEquals(List.of(user.getId()), result.get(1).participantUserIds());
        verify(messages).findLatestByChannelIds(anyCollection());
        verifyNoMoreInteractions(messages);
        verify(channels, never()).findAll();
        verify(statuses, never()).findAll();
    }

    @Test
    void emptyChannelListDoesNotLoadMessages() {
        assertTrue(service.findAllByUserId(UUID.randomUUID()).isEmpty());
        verifyNoInteractions(messages);
    }
}
